package io.nianliu.crema.core.geom;

/**
 * 轴对齐矩形（逻辑像素坐标系，左上角为原点）。
 *
 * @param x      左上角 X
 * @param y      左上角 Y
 * @param width  宽度（非负）
 * @param height 高度（非负）
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record Rect(double x, double y, double width, double height) {

    /** 空矩形。 */
    public static final Rect ZERO = new Rect(0.0, 0.0, 0.0, 0.0);

    public Rect {
        width = Math.max(0.0, Double.isNaN(width) ? 0.0 : width);
        height = Math.max(0.0, Double.isNaN(height) ? 0.0 : height);
    }

    /** 由左上角与尺寸构建矩形。 */
    public static Rect of(Point origin, Size size) {
        return new Rect(origin.x(), origin.y(), size.width(), size.height());
    }

    /** 由左右上下边界构建矩形。 */
    public static Rect fromLTRB(double left, double top, double right, double bottom) {
        return new Rect(left, top, Math.max(0.0, right - left), Math.max(0.0, bottom - top));
    }

    public double left() { return x; }

    public double top() { return y; }

    public double right() { return x + width; }

    public double bottom() { return y + height; }

    public double centerX() { return x + width * 0.5; }

    public double centerY() { return y + height * 0.5; }

    public Point origin() { return new Point(x, y); }

    public Size size() { return new Size(width, height); }

    public boolean isEmpty() { return width <= 0.0 || height <= 0.0; }

    public double area() { return width * height; }

    /** 判断逻辑点是否在矩形内（左闭右开）。 */
    public boolean contains(double px, double py) {
        return px >= x && px < right() && py >= y && py < bottom();
    }

    public boolean contains(Point p) {
        return p != null && contains(p.x(), p.y());
    }

    /** 判断当前矩形是否完全包含另一个矩形。 */
    public boolean contains(Rect other) {
        if (other == null || other.isEmpty()) {
            return true;
        }
        return other.x >= x && other.y >= y && other.right() <= right() && other.bottom() <= bottom();
    }

    /** 判断两个矩形是否相交。 */
    public boolean intersects(Rect other) {
        if (other == null || isEmpty() || other.isEmpty()) {
            return false;
        }
        return x < other.right() && right() > other.x && y < other.bottom() && bottom() > other.y;
    }

    /** 求两个矩形的交集，不相交返回 ZERO。 */
    public Rect intersection(Rect other) {
        if (!intersects(other)) {
            return ZERO;
        }
        double l = Math.max(x, other.x);
        double t = Math.max(y, other.y);
        double r = Math.min(right(), other.right());
        double b = Math.min(bottom(), other.bottom());
        return fromLTRB(l, t, r, b);
    }

    /** 求两个矩形的最小包围并集。 */
    public Rect union(Rect other) {
        if (other == null || other.isEmpty()) {
            return this;
        }
        if (isEmpty()) {
            return other;
        }
        double l = Math.min(x, other.x);
        double t = Math.min(y, other.y);
        double r = Math.max(right(), other.right());
        double b = Math.max(bottom(), other.bottom());
        return fromLTRB(l, t, r, b);
    }

    /** 平移矩形。 */
    public Rect offset(double dx, double dy) {
        return new Rect(x + dx, y + dy, width, height);
    }

    /** 内缩矩形（按边距收缩）。 */
    public Rect deflate(Insets insets) {
        if (insets == null) {
            return this;
        }
        double w = Math.max(0.0, width - insets.horizontal());
        double h = Math.max(0.0, height - insets.vertical());
        return new Rect(x + insets.left(), y + insets.top(), w, h);
    }

    /** 外扩矩形。 */
    public Rect inflate(double dx, double dy) {
        return new Rect(x - dx, y - dy, Math.max(0.0, width + dx * 2.0), Math.max(0.0, height + dy * 2.0));
    }
}
