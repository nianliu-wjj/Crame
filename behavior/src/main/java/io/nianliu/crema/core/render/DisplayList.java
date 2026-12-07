package io.nianliu.crema.core.render;

import io.nianliu.crema.core.geom.Rect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 帧级显示列表（有序绘制指令序列），可跨帧清空复用并供 Java2D/Skia/原生桥统一消费。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class DisplayList {

    private final List<DisplayListOp> ops;
    private int culledCount;

    public DisplayList() {
        this(256);
    }

    public DisplayList(int initialCapacity) {
        this.ops = new ArrayList<>(Math.max(16, initialCapacity));
    }

    /** 追加一条图元或状态栈操作。 */
    public void add(DisplayListOp op) {
        if (op != null) {
            ops.add(op);
        }
    }

    /** 合并另一段子显示列表（支持绘制区间复用与回放）。 */
    public void append(DisplayList other) {
        if (other != null && !other.ops.isEmpty()) {
            ops.addAll(other.ops);
        }
    }

    /** 记录因视口裁剪跳过的图元数量。 */
    public void recordCulled() {
        culledCount++;
    }

    public int culledCount() {
        return culledCount;
    }

    public List<DisplayListOp> ops() {
        return Collections.unmodifiableList(ops);
    }

    public int size() {
        return ops.size();
    }

    public boolean isEmpty() {
        return ops.isEmpty();
    }

    /** 清空指令供下一帧复用底层数组，减少 GC 分配。 */
    public void clear() {
        ops.clear();
        culledCount = 0;
    }

    /** 按给定逻辑矩形估算视口可见性，辅助裁剪判断。 */
    public static boolean isVisible(Rect target, Rect viewport) {
        if (viewport == null || viewport.isEmpty()) {
            return true;
        }
        return target != null && !target.isEmpty() && target.intersects(viewport);
    }
}
