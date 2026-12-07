package io.nianliu.crema.core.render;

import io.nianliu.crema.core.geom.Rect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * 脏区与多缓冲历史追踪器（对标 CPUI 三矩形无分配脏区 + 4 代 buffer-age 补账 + 60% 阈值退化全帧）。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class DamageTracker {

    private static final Logger log = LoggerFactory.getLogger(DamageTracker.class);

    /** 保守脏矩形数量上限，超出自动合并最近矩形避免碎片化。 */
    public static final int MAX_RECTS = 3;
    /** 脏面积占总视口超过该比例时退化为整帧重绘。 */
    public static final double FULL_REPAINT_THRESHOLD = 0.60;
    /** 保留的历史帧损伤代数（适配双/三缓冲交换链 buffer-age）。 */
    public static final int HISTORY_DEPTH = 4;

    private final List<Rect> currentRects = new ArrayList<>(MAX_RECTS);
    private final Deque<List<Rect>> history = new ArrayDeque<>(HISTORY_DEPTH);
    private boolean fullRepaint = true;

    /** 标记整帧脏。 */
    public void markFull() {
        fullRepaint = true;
        currentRects.clear();
    }

    /** 追加一个局部脏矩形。 */
    public void addDamage(Rect rect) {
        if (fullRepaint || rect == null || rect.isEmpty()) {
            return;
        }
        for (int i = 0; i < currentRects.size(); i++) {
            Rect existing = currentRects.get(i);
            if (existing.contains(rect)) {
                return;
            }
            if (existing.intersects(rect)) {
                currentRects.set(i, existing.union(rect));
                return;
            }
        }
        if (currentRects.size() < MAX_RECTS) {
            currentRects.add(rect);
        } else {
            // 超过 3 个矩形时选择合并后面积增量最小的槽位合并
            int bestIdx = 0;
            double bestIncrease = Double.POSITIVE_INFINITY;
            for (int i = 0; i < currentRects.size(); i++) {
                Rect r = currentRects.get(i);
                double inc = r.union(rect).area() - r.area();
                if (inc < bestIncrease) {
                    bestIncrease = inc;
                    bestIdx = i;
                }
            }
            currentRects.set(bestIdx, currentRects.get(bestIdx).union(rect));
        }
    }

    public boolean isDirty() {
        return fullRepaint || !currentRects.isEmpty();
    }

    public boolean isFullRepaint() {
        return fullRepaint;
    }

    /**
     * 计算当前帧结合 {@code bufferAge}（1 表示单缓冲，2 表示双缓冲，3 表示三缓冲）后的合并脏矩形。
     * 若脏面积占比超过 {@link #FULL_REPAINT_THRESHOLD}，自动退化为整个视口矩形。
     */
    public Rect resolveDamageBounds(Rect viewport, int bufferAge) {
        if (viewport == null || viewport.isEmpty()) {
            return Rect.ZERO;
        }
        if (fullRepaint) {
            return viewport;
        }
        List<Rect> merged = new ArrayList<>(currentRects);
        int extraFrames = Math.max(0, Math.min(HISTORY_DEPTH, bufferAge - 1));
        int count = 0;
        for (List<Rect> past : history) {
            if (count++ >= extraFrames) {
                break;
            }
            merged.addAll(past);
        }
        if (merged.isEmpty()) {
            return Rect.ZERO;
        }
        double totalArea = 0.0;
        Rect union = Rect.ZERO;
        for (Rect r : merged) {
            Rect clipped = r.intersection(viewport);
            if (!clipped.isEmpty()) {
                totalArea += clipped.area();
                union = union.union(clipped);
            }
        }
        double ratio = totalArea / viewport.area();
        if (ratio >= FULL_REPAINT_THRESHOLD) {
            if (log.isTraceEnabled()) {
                log.trace("脏区占比 {} 超过阈值 {}，退化为全帧重绘", ratio, FULL_REPAINT_THRESHOLD);
            }
            return viewport;
        }
        return union;
    }

    /** 提交本帧脏区进入历史队列并重置当前帧状态。 */
    public void commitFrame(Rect viewport) {
        List<Rect> snapshot;
        if (fullRepaint) {
            snapshot = viewport != null ? List.of(viewport) : List.of();
        } else {
            snapshot = List.copyOf(currentRects);
        }
        if (history.size() >= HISTORY_DEPTH) {
            history.removeLast();
        }
        history.addFirst(snapshot);
        currentRects.clear();
        fullRepaint = false;
    }

    public List<Rect> currentRects() {
        return Collections.unmodifiableList(currentRects);
    }
}
