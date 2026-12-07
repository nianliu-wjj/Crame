package io.nianliu.crema.core;

import io.nianliu.crema.core.a11y.Role;
import io.nianliu.crema.core.a11y.Semantics;
import io.nianliu.crema.core.a11y.State;
import io.nianliu.crema.core.event.FileDropEvent;
import io.nianliu.crema.core.event.ImeEvent;
import io.nianliu.crema.core.event.KeyEvent;
import io.nianliu.crema.core.event.PointerEvent;
import io.nianliu.crema.core.event.ScrollEvent;
import io.nianliu.crema.core.geom.Constraints;
import io.nianliu.crema.core.geom.Insets;
import io.nianliu.crema.core.geom.LayoutDirection;
import io.nianliu.crema.core.geom.Point;
import io.nianliu.crema.core.geom.Rect;
import io.nianliu.crema.core.geom.Size;
import io.nianliu.crema.core.render.DisplayList;
import io.nianliu.crema.core.render.PaintContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * 保留模式元素树基类（对标 GPUI Element + Floem View + Flutter RenderObject）。
 * <p>
 * 负责父子挂载/卸载、测量缓存、脏标记向上传播、Relayout/Repaint 边界、
 * 显式/百分比/最小最大/宽高比尺寸约束、绝对定位与 {@code zIndex} 排序、
 * 上下文 Provider 注入/查找、命中测试、RTL 方向继承、交互状态与无障碍语义生成。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public abstract class Element {

    private static final Logger log = LoggerFactory.getLogger(Element.class);

    private static final AtomicLong ID_SEQ = new AtomicLong(1);

    private final long uniqueId = ID_SEQ.getAndIncrement();
    private String key;
    private String debugName;

    private Element parent;
    private final List<Element> children = new ArrayList<>();
    private final ReactiveScope lifecycleScope = new ReactiveScope(null);

    // 布局属性与约束参数
    private double explicitWidth = Double.NaN;
    private double explicitHeight = Double.NaN;
    private double widthPercent = Double.NaN;
    private double heightPercent = Double.NaN;
    private double minWidth = 0.0;
    private double maxWidth = Double.POSITIVE_INFINITY;
    private double minHeight = 0.0;
    private double maxHeight = Double.POSITIVE_INFINITY;
    private double aspectRatio = Double.NaN;
    private Insets padding = Insets.ZERO;
    private Insets margin = Insets.ZERO;
    private double flexGrow = 0.0;
    private double flexShrink = 1.0;
    private double flexBasis = Double.NaN;
    private int shrinkPriority = 0;

    // Grid 定位属性
    private int gridRow = -1;
    private int gridColumn = -1;
    private int rowSpan = 1;
    private int colSpan = 1;

    // 定位与层叠属性
    private boolean absolutePosition = false;
    private boolean fixedPosition = false;
    private double insetTop = Double.NaN;
    private double insetRight = Double.NaN;
    private double insetBottom = Double.NaN;
    private double insetLeft = Double.NaN;
    private int zIndex = 0;
    private boolean clipContent = false;
    private boolean visible = true;
    private double opacity = 1.0;

    // 边界与缓存字段
    private boolean relayoutBoundary = false;
    private boolean repaintBoundary = false;
    private boolean layoutDirty = true;
    private boolean paintDirty = true;
    private Constraints lastConstraints;
    private Size measuredSize = Size.ZERO;
    private Rect bounds = Rect.ZERO;
    private DisplayList cachedRepaintList;

    // 交互、焦点、方向、主题代次
    private boolean focusable = false;
    private int tabIndex = 0;
    private String tabGroup = "";
    private boolean disabled = false;
    private boolean hovered = false;
    private boolean pressed = false;
    private boolean focused = false;
    private boolean focusVisible = false;
    private boolean selected = false;
    private boolean ignoreHitTest = false;
    private CursorStyle cursor = CursorStyle.DEFAULT;
    private LayoutDirection layoutDirection; // null 表示继承祖先
    private long appliedThemeGeneration = -1L;

    // 样式扩展属性与类名（供 Tailwind/UnoCSS 样式引擎消费）
    private final List<String> styleClasses = new ArrayList<>();
    private final Map<String, Object> dataAttributes = new HashMap<>();
    private Map<ContextKey<?>, Object> providedContexts;

    // 事件回调
    private Consumer<PointerEvent> onPointerDown;
    private Consumer<PointerEvent> onPointerUp;
    private Consumer<PointerEvent> onPointerMove;
    private Consumer<PointerEvent> onContextMenu;
    private Consumer<KeyEvent> onKeyEvent;
    private Consumer<ScrollEvent> onScroll;
    private Consumer<ImeEvent> onImeEvent;
    private Consumer<FileDropEvent> onFileDrop;
    private Runnable onLayoutInvalidated;
    private Runnable onPaintInvalidated;

    public long uniqueId() { return uniqueId; }

    public String key() { return key; }

    public Element key(String key) {
        this.key = key;
        return this;
    }

    public String debugName() {
        return debugName != null ? debugName : getClass().getSimpleName() + "#" + uniqueId;
    }

    public Element debugName(String debugName) {
        this.debugName = debugName;
        return this;
    }

    public Element parent() { return parent; }

    public List<Element> children() {
        return Collections.unmodifiableList(children);
    }

    public int childCount() { return children.size(); }

    public ReactiveScope lifecycleScope() { return lifecycleScope; }

    /** 添加子元素并触发生命周期挂载。 */
    public Element addChild(Element child) {
        Objects.requireNonNull(child, "child 不能为空");
        if (child == this) {
            throw new IllegalArgumentException("不能将元素添加为自身子节点");
        }
        if (child.parent != null) {
            child.parent.removeChild(child);
        }
        children.add(child);
        child.parent = this;
        child.onMount();
        markNeedsLayout();
        return this;
    }

    /** 在指定索引插入子元素。 */
    public Element insertChild(int index, Element child) {
        Objects.requireNonNull(child, "child 不能为空");
        if (child.parent != null) {
            child.parent.removeChild(child);
        }
        int clamped = Math.max(0, Math.min(children.size(), index));
        children.add(clamped, child);
        child.parent = this;
        child.onMount();
        markNeedsLayout();
        return this;
    }

    /** 移除子元素并触发生命周期卸载。 */
    public boolean removeChild(Element child) {
        if (child == null || !children.remove(child)) {
            return false;
        }
        child.parent = null;
        child.onUnmount();
        markNeedsLayout();
        return true;
    }

    /** 清空全部子元素。 */
    public void clearChildren() {
        if (children.isEmpty()) {
            return;
        }
        List<Element> snapshot = new ArrayList<>(children);
        children.clear();
        for (Element child : snapshot) {
            child.parent = null;
            child.onUnmount();
        }
        markNeedsLayout();
    }

    /** 元素挂载到父树时的钩子（可重写）。 */
    protected void onMount() {
        if (log.isTraceEnabled()) {
            log.trace("挂载元素 {}", debugName());
        }
    }

    /** 元素从父树卸载时的钩子（自动清理当前作用域订阅）。 */
    protected void onUnmount() {
        if (log.isTraceEnabled()) {
            log.trace("卸载元素 {}", debugName());
        }
        lifecycleScope.dispose();
    }

    // ==================== 尺寸与布局配置（链式 API） ====================

    public Element width(double w) { this.explicitWidth = w; markNeedsLayout(); return this; }
    public Element height(double h) { this.explicitHeight = h; markNeedsLayout(); return this; }
    public Element size(double w, double h) { this.explicitWidth = w; this.explicitHeight = h; markNeedsLayout(); return this; }
    public Element widthPercent(double pct) { this.widthPercent = pct; markNeedsLayout(); return this; }
    public Element heightPercent(double pct) { this.heightPercent = pct; markNeedsLayout(); return this; }
    public Element minWidth(double w) { this.minWidth = Math.max(0, w); markNeedsLayout(); return this; }
    public Element maxWidth(double w) { this.maxWidth = Math.max(0, w); markNeedsLayout(); return this; }
    public Element minHeight(double h) { this.minHeight = Math.max(0, h); markNeedsLayout(); return this; }
    public Element maxHeight(double h) { this.maxHeight = Math.max(0, h); markNeedsLayout(); return this; }
    public Element aspectRatio(double ratio) { this.aspectRatio = ratio > 0 ? ratio : Double.NaN; markNeedsLayout(); return this; }
    public Element padding(Insets insets) { this.padding = insets != null ? insets : Insets.ZERO; markNeedsLayout(); return this; }
    public Element padding(double all) { return padding(Insets.all(all)); }
    public Element padding(double h, double v) { return padding(Insets.symmetric(h, v)); }
    public Element margin(Insets insets) { this.margin = insets != null ? insets : Insets.ZERO; markNeedsLayout(); return this; }
    public Element margin(double all) { return margin(Insets.all(all)); }
    public Element flexGrow(double grow) { this.flexGrow = Math.max(0, grow); markNeedsLayout(); return this; }
    public Element flexShrink(double shrink) { this.flexShrink = Math.max(0, shrink); markNeedsLayout(); return this; }
    public Element flexBasis(double basis) { this.flexBasis = basis; markNeedsLayout(); return this; }
    public Element shrinkPriority(int priority) { this.shrinkPriority = priority; markNeedsLayout(); return this; }
    public Element gridPosition(int row, int col) { this.gridRow = row; this.gridColumn = col; markNeedsLayout(); return this; }
    public Element gridSpan(int rowSpan, int colSpan) { this.rowSpan = Math.max(1, rowSpan); this.colSpan = Math.max(1, colSpan); markNeedsLayout(); return this; }
    public Element absolute(boolean abs) { this.absolutePosition = abs; markNeedsLayout(); return this; }
    public Element fixed(boolean fixed) { this.fixedPosition = fixed; this.absolutePosition = fixed; markNeedsLayout(); return this; }
    public Element inset(double top, double right, double bottom, double left) {
        this.insetTop = top; this.insetRight = right; this.insetBottom = bottom; this.insetLeft = left;
        markNeedsLayout();
        return this;
    }
    public Element zIndex(int z) { this.zIndex = z; markNeedsPaint(); return this; }
    public Element clipContent(boolean clip) { this.clipContent = clip; markNeedsPaint(); return this; }
    public Element visible(boolean visible) {
        if (this.visible != visible) {
            this.visible = visible;
            markNeedsLayout();
        }
        return this;
    }
    public Element opacity(double opacity) {
        this.opacity = Math.max(0.0, Math.min(1.0, opacity));
        markNeedsPaint();
        return this;
    }
    public Element relayoutBoundary(boolean boundary) { this.relayoutBoundary = boundary; return this; }
    public Element repaintBoundary(boolean boundary) { this.repaintBoundary = boundary; markNeedsPaint(); return this; }
    public Element focusable(boolean focusable) { this.focusable = focusable; return this; }
    public Element tabIndex(int tabIndex) { this.tabIndex = tabIndex; return this; }
    public Element tabGroup(String group) { this.tabGroup = group != null ? group : ""; return this; }
    public Element disabled(boolean disabled) { this.disabled = disabled; markNeedsPaint(); return this; }
    public Element selected(boolean selected) { this.selected = selected; markNeedsPaint(); return this; }
    public Element ignoreHitTest(boolean ignore) { this.ignoreHitTest = ignore; return this; }
    public Element cursor(CursorStyle cursor) { this.cursor = cursor != null ? cursor : CursorStyle.DEFAULT; return this; }
    public Element layoutDirection(LayoutDirection dir) { this.layoutDirection = dir; markNeedsLayout(); return this; }

    public Element addStyleClass(String cls) {
        if (cls != null && !cls.isBlank()) {
            for (String token : cls.trim().split("\\s+")) {
                if (!styleClasses.contains(token)) {
                    styleClasses.add(token);
                }
            }
            markNeedsPaint();
        }
        return this;
    }

    public List<String> styleClasses() { return Collections.unmodifiableList(styleClasses); }

    public Element dataAttr(String key, Object value) {
        if (key != null) {
            if (value == null) dataAttributes.remove(key);
            else dataAttributes.put(key, value);
            markNeedsPaint();
        }
        return this;
    }

    public Map<String, Object> dataAttributes() { return Collections.unmodifiableMap(dataAttributes); }

    // Getter 访问器
    public double explicitWidth() { return explicitWidth; }
    public double explicitHeight() { return explicitHeight; }
    public double widthPercent() { return widthPercent; }
    public double heightPercent() { return heightPercent; }
    public double minWidth() { return minWidth; }
    public double maxWidth() { return maxWidth; }
    public double minHeight() { return minHeight; }
    public double maxHeight() { return maxHeight; }
    public double aspectRatio() { return aspectRatio; }
    public Insets padding() { return padding; }
    public Insets margin() { return margin; }
    public double flexGrow() { return flexGrow; }
    public double flexShrink() { return flexShrink; }
    public double flexBasis() { return flexBasis; }
    public int shrinkPriority() { return shrinkPriority; }
    public int gridRow() { return gridRow; }
    public int gridColumn() { return gridColumn; }
    public int rowSpan() { return rowSpan; }
    public int colSpan() { return colSpan; }
    public boolean isAbsolute() { return absolutePosition; }
    public boolean isFixed() { return fixedPosition; }
    public double insetTop() { return insetTop; }
    public double insetRight() { return insetRight; }
    public double insetBottom() { return insetBottom; }
    public double insetLeft() { return insetLeft; }
    public int zIndex() { return zIndex; }
    public boolean clipContent() { return clipContent; }
    public boolean isVisible() { return visible; }
    public double opacity() { return opacity; }
    public boolean isFocusable() { return focusable && visible && !disabled; }
    public int tabIndex() { return tabIndex; }
    public String tabGroup() { return tabGroup; }
    public boolean isDisabled() { return disabled; }
    public boolean isHovered() { return hovered; }
    public boolean isPressed() { return pressed; }
    public boolean isFocused() { return focused; }
    public boolean isFocusVisible() { return focusVisible; }
    public boolean isSelected() { return selected; }
    public boolean isIgnoreHitTest() { return ignoreHitTest; }
    public CursorStyle cursor() { return cursor; }
    public Size measuredSize() { return measuredSize; }
    public Rect bounds() { return bounds; }
    public boolean isLayoutDirty() { return layoutDirty; }
    public boolean isPaintDirty() { return paintDirty; }
    public long appliedThemeGeneration() { return appliedThemeGeneration; }

    /** 获取当前有效布局方向（自身未指定则沿祖先链继承，默认 LTR）。 */
    public LayoutDirection effectiveLayoutDirection() {
        Element cur = this;
        while (cur != null) {
            if (cur.layoutDirection != null) {
                return cur.layoutDirection;
            }
            cur = cur.parent;
        }
        return LayoutDirection.LTR;
    }

    /** 判断本元素或任一祖先是否被禁用（对齐 EUI-NEO disabled-subtree）。 */
    public boolean isEffectivelyDisabled() {
        Element cur = this;
        while (cur != null) {
            if (cur.disabled) {
                return true;
            }
            cur = cur.parent;
        }
        return false;
    }

    // ==================== 上下文注入与查找 ====================

    /** 向本节点及后代子树注入类型化上下文。 */
    public <T> Element provideContext(ContextKey<T> key, T value) {
        Objects.requireNonNull(key, "ContextKey 不能为空");
        if (providedContexts == null) {
            providedContexts = new HashMap<>();
        }
        providedContexts.put(key, value);
        return this;
    }

    /** 沿祖先链查找上下文值；未找到则返回键默认值。 */
    @SuppressWarnings("unchecked")
    public <T> T findContext(ContextKey<T> key) {
        Objects.requireNonNull(key, "ContextKey 不能为空");
        Element cur = this;
        while (cur != null) {
            if (cur.providedContexts != null && cur.providedContexts.containsKey(key)) {
                return (T) cur.providedContexts.get(key);
            }
            cur = cur.parent;
        }
        return key.defaultValue();
    }

    // ==================== 脏标记传播 ====================

    public void setInvalidationHooks(Runnable onLayout, Runnable onPaint) {
        this.onLayoutInvalidated = onLayout;
        this.onPaintInvalidated = onPaint;
    }

    /** 标记本节点需要重新布局，向上传播直到根节点或遇到 RelayoutBoundary。 */
    public void markNeedsLayout() {
        layoutDirty = true;
        paintDirty = true;
        cachedRepaintList = null;
        if (onLayoutInvalidated != null) {
            onLayoutInvalidated.run();
        }
        if (!relayoutBoundary && parent != null) {
            parent.markNeedsLayout();
        }
    }

    /** 标记本节点需要重绘，仅失效绘制缓存而不触发全树重排。 */
    public void markNeedsPaint() {
        paintDirty = true;
        cachedRepaintList = null;
        if (onPaintInvalidated != null) {
            onPaintInvalidated.run();
        }
        if (parent != null) {
            parent.markNeedsPaint();
        }
    }

    /** 标记本节点已同步到最新主题代次（子类可重写以刷新缓存样式）。 */
    public void syncThemeGeneration(long generation) {
        if (this.appliedThemeGeneration != generation) {
            this.appliedThemeGeneration = generation;
            onThemeUpdated(generation);
            markNeedsPaint();
        }
    }

    protected void onThemeUpdated(long generation) {}

    // ==================== Measure / Arrange / Paint / HitTest 全链路 ====================

    /**
     * 测量阶段入口：应用显式尺寸、百分比、min/max 约束与测量缓存短路。
     */
    public final Size measure(Constraints incoming) {
        if (!visible) {
            this.measuredSize = Size.ZERO;
            this.layoutDirty = false;
            return Size.ZERO;
        }
        Constraints effective = resolveConstraints(incoming);
        // 稳态测量缓存短路：非脏且约束完全一致时直接复用
        if (!layoutDirty && effective.equals(lastConstraints) && measuredSize != null) {
            return measuredSize;
        }
        Size raw = measureContent(effective);
        Size adjusted = applyAspectRatio(raw, effective);
        Size finalSize = effective.constrain(adjusted);
        this.lastConstraints = effective;
        this.measuredSize = finalSize;
        this.layoutDirty = false;
        return finalSize;
    }

    /** 根据自身显式宽高、百分比、min/max 合成有效约束。 */
    protected Constraints resolveConstraints(Constraints incoming) {
        double loW = Math.max(incoming.minWidth(), minWidth);
        double hiW = Math.min(incoming.maxWidth(), maxWidth);
        double loH = Math.max(incoming.minHeight(), minHeight);
        double hiH = Math.min(incoming.maxHeight(), maxHeight);

        double targetW = explicitWidth;
        if (Double.isNaN(targetW) && !Double.isNaN(widthPercent) && incoming.hasBoundedWidth()) {
            targetW = incoming.maxWidth() * widthPercent;
        }
        if (!Double.isNaN(targetW)) {
            double clampedW = Math.max(loW, Math.min(hiW, targetW));
            loW = clampedW;
            hiW = clampedW;
        }

        double targetH = explicitHeight;
        if (Double.isNaN(targetH) && !Double.isNaN(heightPercent) && incoming.hasBoundedHeight()) {
            targetH = incoming.maxHeight() * heightPercent;
        }
        if (!Double.isNaN(targetH)) {
            double clampedH = Math.max(loH, Math.min(hiH, targetH));
            loH = clampedH;
            hiH = clampedH;
        }

        return new Constraints(loW, Math.max(loW, hiW), loH, Math.max(loH, hiH));
    }

    private Size applyAspectRatio(Size size, Constraints c) {
        if (Double.isNaN(aspectRatio) || aspectRatio <= 0) {
            return size;
        }
        if (size.width() > 0 && size.height() <= 0) {
            return c.constrain(size.width(), size.width() / aspectRatio);
        }
        if (size.height() > 0 && size.width() <= 0) {
            return c.constrain(size.height() * aspectRatio, size.height());
        }
        if (size.width() > 0) {
            return c.constrain(size.width(), size.width() / aspectRatio);
        }
        return size;
    }

    /** 子类重写：计算内容期望尺寸（默认测量所有子节点取最大包围尺寸并加上内边距）。 */
    protected Size measureContent(Constraints constraints) {
        Constraints inner = constraints.deflate(padding);
        double maxW = 0.0;
        double maxH = 0.0;
        for (Element child : children) {
            if (!child.isVisible()) continue;
            Size cs = child.measure(inner.loosen());
            maxW = Math.max(maxW, cs.width() + child.margin().horizontal());
            maxH = Math.max(maxH, cs.height() + child.margin().vertical());
        }
        return new Size(maxW + padding.horizontal(), maxH + padding.vertical());
    }

    /** 返回文本或组件基线距顶部的偏移（用于 Flex 基线对齐，默认返回高度的 80%）。 */
    public double baselineOffset() {
        return measuredSize.height() * 0.8;
    }

    /**
     * 布局排列阶段入口：写入最终边界并递归排列子节点。
     */
    public final void arrange(Rect targetBounds) {
        if (!visible) {
            this.bounds = Rect.ZERO;
            return;
        }
        this.bounds = targetBounds;
        arrangeChildren(targetBounds);
    }

    /** 子类重写：安排子元素位置（默认按内容区左上角或绝对定位排列）。 */
    protected void arrangeChildren(Rect bounds) {
        Rect content = bounds.deflate(padding);
        LayoutDirection dir = effectiveLayoutDirection();
        for (Element child : children) {
            if (!child.isVisible()) continue;
            Size cs = child.measuredSize();
            if (child.isAbsolute()) {
                double x = !Double.isNaN(child.insetLeft())
                        ? content.x() + child.insetLeft()
                        : (!Double.isNaN(child.insetRight())
                        ? content.right() - child.insetRight() - cs.width()
                        : content.x());
                double y = !Double.isNaN(child.insetTop())
                        ? content.y() + child.insetTop()
                        : (!Double.isNaN(child.insetBottom())
                        ? content.bottom() - child.insetBottom() - cs.height()
                        : content.y());
                child.arrange(new Rect(x, y, cs.width(), cs.height()));
            } else {
                Insets m = child.margin().resolve(dir);
                double x = dir.arrangeX(content.x(), content.width(), m.left(), cs.width());
                child.arrange(new Rect(x, content.y() + m.top(), cs.width(), cs.height()));
            }
        }
    }

    /**
     * 绘制阶段入口：处理可见性、透明度层、内容裁剪、RepaintBoundary 缓存及按 {@code zIndex} 排序的子节点绘制。
     */
    public final void paint(PaintContext ctx) {
        if (!visible || opacity <= 0.0 || bounds.isEmpty()) {
            return;
        }
        if (repaintBoundary && !paintDirty && cachedRepaintList != null) {
            ctx.displayList().append(cachedRepaintList);
            return;
        }

        PaintContext activeCtx = ctx;
        DisplayList boundaryList = null;
        if (repaintBoundary) {
            boundaryList = new DisplayList();
            activeCtx = new PaintContext(boundaryList, ctx.textMeasurer(), ctx.viewport());
        }

        boolean pushedOpacity = opacity < 0.9999;
        if (pushedOpacity) {
            activeCtx.pushOpacity(opacity);
        }
        if (clipContent) {
            activeCtx.pushClip(bounds);
        }

        paintSelf(activeCtx);
        paintChildren(activeCtx);

        if (clipContent) {
            activeCtx.popClip();
        }
        if (pushedOpacity) {
            activeCtx.popOpacity();
        }

        paintDirty = false;
        if (repaintBoundary && boundaryList != null) {
            cachedRepaintList = boundaryList;
            ctx.displayList().append(boundaryList);
        }
    }

    /** 子类重写：绘制自身外观。 */
    protected void paintSelf(PaintContext ctx) {}

    /** 按 zIndex 从低到高顺序绘制全部可见子节点。 */
    protected void paintChildren(PaintContext ctx) {
        if (children.isEmpty()) {
            return;
        }
        boolean needsSort = false;
        int firstZ = children.get(0).zIndex;
        for (int i = 1; i < children.size(); i++) {
            if (children.get(i).zIndex != firstZ) {
                needsSort = true;
                break;
            }
        }
        if (!needsSort) {
            for (Element child : children) {
                child.paint(ctx);
            }
        } else {
            List<Element> sorted = new ArrayList<>(children);
            sorted.sort(Comparator.comparingInt(Element::zIndex));
            for (Element child : sorted) {
                child.paint(ctx);
            }
        }
    }

    /**
     * 命中测试：按 zIndex 从高到低、绘制倒序测试最顶层命中的可见元素。
     */
    public Element hitTest(Point point) {
        if (!visible || ignoreHitTest || point == null) {
            return null;
        }
        if (clipContent && !bounds.contains(point)) {
            return null;
        }
        if (!children.isEmpty()) {
            List<Element> sorted = new ArrayList<>(children);
            sorted.sort(Comparator.comparingInt(Element::zIndex));
            for (int i = sorted.size() - 1; i >= 0; i--) {
                Element hit = sorted.get(i).hitTest(point);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return bounds.contains(point) ? this : null;
    }

    // ==================== 交互状态与事件钩子 ====================

    public void setHovered(boolean hovered) {
        if (this.hovered != hovered) {
            this.hovered = hovered;
            markNeedsPaint();
        }
    }

    public void setPressed(boolean pressed) {
        if (this.pressed != pressed) {
            this.pressed = pressed;
            markNeedsPaint();
        }
    }

    public void setFocused(boolean focused, boolean focusVisible) {
        boolean changed = this.focused != focused || this.focusVisible != focusVisible;
        this.focused = focused;
        this.focusVisible = focused && focusVisible;
        if (changed) {
            onFocusChanged(focused);
            markNeedsPaint();
        }
    }

    protected void onFocusChanged(boolean focused) {}

    public Element onPointerDown(Consumer<PointerEvent> handler) { this.onPointerDown = handler; return this; }
    public Element onPointerUp(Consumer<PointerEvent> handler) { this.onPointerUp = handler; return this; }
    public Element onPointerMove(Consumer<PointerEvent> handler) { this.onPointerMove = handler; return this; }
    public Element onContextMenu(Consumer<PointerEvent> handler) { this.onContextMenu = handler; return this; }
    public Element onKeyEvent(Consumer<KeyEvent> handler) { this.onKeyEvent = handler; return this; }
    public Element onScroll(Consumer<ScrollEvent> handler) { this.onScroll = handler; return this; }
    public Element onImeEvent(Consumer<ImeEvent> handler) { this.onImeEvent = handler; return this; }
    public Element onFileDrop(Consumer<FileDropEvent> handler) { this.onFileDrop = handler; return this; }

    /** 处理指针事件；返回 true 表示事件已被消费，阻止继续冒泡。 */
    public boolean handlePointerEvent(PointerEvent event) {
        if (isEffectivelyDisabled()) {
            return false;
        }
        return switch (event.kind()) {
            case DOWN -> {
                if (event.isRightButton() && onContextMenu != null) {
                    onContextMenu.accept(event);
                    yield true;
                }
                if (onPointerDown != null) {
                    onPointerDown.accept(event);
                    yield true;
                }
                yield false;
            }
            case UP -> {
                if (onPointerUp != null) {
                    onPointerUp.accept(event);
                    yield true;
                }
                yield false;
            }
            case MOVE -> {
                if (onPointerMove != null) {
                    onPointerMove.accept(event);
                    yield true;
                }
                yield false;
            }
            default -> false;
        };
    }

    /** 处理键盘事件；返回 true 表示已消费。 */
    public boolean handleKeyEvent(KeyEvent event) {
        if (isEffectivelyDisabled()) {
            return false;
        }
        if (onKeyEvent != null) {
            onKeyEvent.accept(event);
            return true;
        }
        return false;
    }

    /** 处理滚动事件；返回 true 表示已消费。 */
    public boolean handleScrollEvent(ScrollEvent event) {
        if (isEffectivelyDisabled()) {
            return false;
        }
        if (onScroll != null) {
            onScroll.accept(event);
            return true;
        }
        return false;
    }

    /** 处理输入法事件；返回 true 表示已消费。 */
    public boolean handleImeEvent(ImeEvent event) {
        if (isEffectivelyDisabled()) {
            return false;
        }
        if (onImeEvent != null) {
            onImeEvent.accept(event);
            return true;
        }
        return false;
    }

    /** 处理文件拖放事件；返回 true 表示已消费。 */
    public boolean handleFileDropEvent(FileDropEvent event) {
        if (isEffectivelyDisabled()) {
            return false;
        }
        if (onFileDrop != null) {
            onFileDrop.accept(event);
            return true;
        }
        return false;
    }

    /**
     * 构建当前节点的无障碍语义描述（各具体组件重写此方法以补全角色、名称、值与可执行动作）。
     */
    public Semantics buildSemantics() {
        return Semantics.of(Role.GENERIC, debugName())
                .state(State.FOCUSABLE, isFocusable())
                .state(State.FOCUSED, focused)
                .state(State.DISABLED, isEffectivelyDisabled())
                .state(State.SELECTED, selected)
                .state(State.HIDDEN, !visible);
    }
}
