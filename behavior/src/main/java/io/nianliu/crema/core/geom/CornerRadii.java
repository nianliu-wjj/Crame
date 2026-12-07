package io.nianliu.crema.core.geom;

/**
 * 四角圆角半径模型，支持自动按矩形尺寸钳制避免圆角重叠。
 *
 * @param topLeft     左上圆角
 * @param topRight    右上圆角
 * @param bottomRight 右下圆角
 * @param bottomLeft  左下圆角
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record CornerRadii(double topLeft, double topRight, double bottomRight, double bottomLeft) {

    /** 无圆角。 */
    public static final CornerRadii ZERO = new CornerRadii(0.0, 0.0, 0.0, 0.0);

    public CornerRadii {
        topLeft = Math.max(0.0, topLeft);
        topRight = Math.max(0.0, topRight);
        bottomRight = Math.max(0.0, bottomRight);
        bottomLeft = Math.max(0.0, bottomLeft);
    }

    /** 四角统一圆角。 */
    public static CornerRadii all(double radius) {
        return new CornerRadii(radius, radius, radius, radius);
    }

    public boolean isZero() {
        return topLeft == 0.0 && topRight == 0.0 && bottomRight == 0.0 && bottomLeft == 0.0;
    }

    public boolean isUniform() {
        return topLeft == topRight && topRight == bottomRight && bottomRight == bottomLeft;
    }

    /** 按 CSS 规范将圆角比例钳制到矩形尺寸范围内，防止相邻角半径之和超出边长。 */
    public CornerRadii clamp(double width, double height) {
        if (width <= 0.0 || height <= 0.0 || isZero()) {
            return ZERO;
        }
        double scale = 1.0;
        double topSum = topLeft + topRight;
        double bottomSum = bottomLeft + bottomRight;
        double leftSum = topLeft + bottomLeft;
        double rightSum = topRight + bottomRight;
        if (topSum > width) scale = Math.min(scale, width / topSum);
        if (bottomSum > width) scale = Math.min(scale, width / bottomSum);
        if (leftSum > height) scale = Math.min(scale, height / leftSum);
        if (rightSum > height) scale = Math.min(scale, height / rightSum);
        if (scale >= 1.0) {
            return this;
        }
        return new CornerRadii(topLeft * scale, topRight * scale, bottomRight * scale, bottomLeft * scale);
    }

    /** RTL 水平镜像圆角。 */
    public CornerRadii resolve(LayoutDirection direction) {
        return direction == LayoutDirection.RTL
                ? new CornerRadii(topRight, topLeft, bottomLeft, bottomRight)
                : this;
    }
}
