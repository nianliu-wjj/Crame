package io.nianliu.crema.core.geom;

/**
 * 四边间距/内边距/外边距模型。
 *
 * @param top    上边距
 * @param right  右边距
 * @param bottom 下边距
 * @param left   左边距
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record Insets(double top, double right, double bottom, double left) {

    /** 零边距。 */
    public static final Insets ZERO = new Insets(0.0, 0.0, 0.0, 0.0);

    /** 四边等距。 */
    public static Insets all(double value) {
        return new Insets(value, value, value, value);
    }

    /** 水平与垂直对称边距。 */
    public static Insets symmetric(double horizontal, double vertical) {
        return new Insets(vertical, horizontal, vertical, horizontal);
    }

    /** 分别指定上、右、下、左。 */
    public static Insets of(double top, double right, double bottom, double left) {
        return new Insets(top, right, bottom, left);
    }

    /** 仅指定横向（左右）。 */
    public static Insets horizontal(double value) {
        return new Insets(0.0, value, 0.0, value);
    }

    /** 仅指定纵向（上下）。 */
    public static Insets vertical(double value) {
        return new Insets(value, 0.0, value, 0.0);
    }

    /** 左右之和。 */
    public double horizontal() {
        return left + right;
    }

    /** 上下之和。 */
    public double vertical() {
        return top + bottom;
    }

    /** 是否全为零。 */
    public boolean isZero() {
        return top == 0.0 && right == 0.0 && bottom == 0.0 && left == 0.0;
    }

    /** 根据布局方向解析逻辑起止边距（RTL 时左右镜像）。 */
    public Insets resolve(LayoutDirection direction) {
        return direction == LayoutDirection.RTL
                ? new Insets(top, left, bottom, right)
                : this;
    }

    /** 逐边取最大值合并两个边距（如安全区合并）。 */
    public Insets max(Insets other) {
        if (other == null) {
            return this;
        }
        return new Insets(
                Math.max(top, other.top),
                Math.max(right, other.right),
                Math.max(bottom, other.bottom),
                Math.max(left, other.left)
        );
    }
}
