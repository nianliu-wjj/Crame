package io.nianliu.crema.core.geom;

/**
 * 布局盒约束模型（约束向下、尺寸向上协议核心）。
 *
 * @param minWidth  最小宽度
 * @param maxWidth  最大宽度（可为 {@link Double#POSITIVE_INFINITY}）
 * @param minHeight 最小高度
 * @param maxHeight 最大高度（可为 {@link Double#POSITIVE_INFINITY}）
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record Constraints(double minWidth, double maxWidth, double minHeight, double maxHeight) {

    /** 完全无界约束。 */
    public static final Constraints UNBOUNDED = new Constraints(0.0, Double.POSITIVE_INFINITY, 0.0, Double.POSITIVE_INFINITY);

    public Constraints {
        minWidth = Math.max(0.0, Double.isNaN(minWidth) ? 0.0 : minWidth);
        minHeight = Math.max(0.0, Double.isNaN(minHeight) ? 0.0 : minHeight);
        maxWidth = Math.max(minWidth, Double.isNaN(maxWidth) ? Double.POSITIVE_INFINITY : maxWidth);
        maxHeight = Math.max(minHeight, Double.isNaN(maxHeight) ? Double.POSITIVE_INFINITY : maxHeight);
    }

    /** 紧约束（固定宽高）。 */
    public static Constraints tight(double width, double height) {
        double w = Math.max(0.0, width);
        double h = Math.max(0.0, height);
        return new Constraints(w, w, h, h);
    }

    /** 紧约束（固定尺寸）。 */
    public static Constraints tight(Size size) {
        return tight(size.width(), size.height());
    }

    /** 松约束（最小为 0，最大为给定宽高）。 */
    public static Constraints loose(double maxWidth, double maxHeight) {
        return new Constraints(0.0, Math.max(0.0, maxWidth), 0.0, Math.max(0.0, maxHeight));
    }

    public boolean hasBoundedWidth() {
        return Double.isFinite(maxWidth);
    }

    public boolean hasBoundedHeight() {
        return Double.isFinite(maxHeight);
    }

    public boolean isTight() {
        return minWidth == maxWidth && minHeight == maxHeight;
    }

    /** 将给定宽高钳制到当前约束区间内。 */
    public Size constrain(double width, double height) {
        double w = Math.max(minWidth, Math.min(maxWidth, width));
        double h = Math.max(minHeight, Math.min(maxHeight, height));
        return new Size(w, h);
    }

    public Size constrain(Size size) {
        return constrain(size.width(), size.height());
    }

    /** 扣除内边距后生成子约束。 */
    public Constraints deflate(Insets insets) {
        if (insets == null || insets.isZero()) {
            return this;
        }
        double h = insets.horizontal();
        double v = insets.vertical();
        double nMinW = Math.max(0.0, minWidth - h);
        double nMaxW = Double.isFinite(maxWidth) ? Math.max(0.0, maxWidth - h) : Double.POSITIVE_INFINITY;
        double nMinH = Math.max(0.0, minHeight - v);
        double nMaxH = Double.isFinite(maxHeight) ? Math.max(0.0, maxHeight - v) : Double.POSITIVE_INFINITY;
        return new Constraints(nMinW, Math.max(nMinW, nMaxW), nMinH, Math.max(nMinH, nMaxH));
    }

    /** 放松下界为 0，保持上界不变。 */
    public Constraints loosen() {
        return new Constraints(0.0, maxWidth, 0.0, maxHeight);
    }

    /** 将另一个约束强制裁剪到当前约束范围内。 */
    public Constraints enforce(Constraints outer) {
        if (outer == null) {
            return this;
        }
        double nMinW = Math.max(outer.minWidth, Math.min(outer.maxWidth, minWidth));
        double nMaxW = Math.max(nMinW, Math.min(outer.maxWidth, maxWidth));
        double nMinH = Math.max(outer.minHeight, Math.min(outer.maxHeight, minHeight));
        double nMaxH = Math.max(nMinH, Math.min(outer.maxHeight, maxHeight));
        return new Constraints(nMinW, nMaxW, nMinH, nMaxH);
    }
}
