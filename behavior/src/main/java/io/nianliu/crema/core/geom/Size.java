package io.nianliu.crema.core.geom;

/**
 * 二维尺寸（宽、高，非负逻辑像素）。
 *
 * @param width  宽度
 * @param height 高度
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record Size(double width, double height) {

    /** 零尺寸。 */
    public static final Size ZERO = new Size(0.0, 0.0);

    public Size {
        width = Math.max(0.0, Double.isNaN(width) ? 0.0 : width);
        height = Math.max(0.0, Double.isNaN(height) ? 0.0 : height);
    }

    /** 是否为空尺寸（宽或高为 0）。 */
    public boolean isEmpty() {
        return width <= 0.0 || height <= 0.0;
    }

    /** 计算面积。 */
    public double area() {
        return width * height;
    }

    /** 缩放尺寸。 */
    public Size scale(double factor) {
        return new Size(width * factor, height * factor);
    }

    /** 扩展尺寸。 */
    public Size expand(double dw, double dh) {
        return new Size(Math.max(0.0, width + dw), Math.max(0.0, height + dh));
    }

    /** 按约束钳制尺寸。 */
    public Size clamp(double minW, double maxW, double minH, double maxH) {
        double w = Math.max(minW, Math.min(maxW, width));
        double h = Math.max(minH, Math.min(maxH, height));
        return new Size(w, h);
    }
}
