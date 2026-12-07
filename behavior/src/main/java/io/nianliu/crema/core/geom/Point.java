package io.nianliu.crema.core.geom;

/**
 * 二维逻辑坐标点（不可变值类型）。
 *
 * @param x X 轴坐标（逻辑像素）
 * @param y Y 轴坐标（逻辑像素）
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record Point(double x, double y) {

    /** 坐标原点 (0, 0)。 */
    public static final Point ZERO = new Point(0.0, 0.0);

    /** 坐标偏移。 */
    public Point offset(double dx, double dy) {
        return new Point(x + dx, y + dy);
    }

    /** 向量相减。 */
    public Point subtract(Point other) {
        return new Point(x - other.x, y - other.y);
    }

    /** 向量相加。 */
    public Point add(Point other) {
        return new Point(x + other.x, y + other.y);
    }

    /** 计算到另一点的欧氏距离。 */
    public double distanceTo(Point other) {
        return Math.hypot(x - other.x, y - other.y);
    }

    /** 按比例缩放坐标。 */
    public Point scale(double factor) {
        return new Point(x * factor, y * factor);
    }
}
