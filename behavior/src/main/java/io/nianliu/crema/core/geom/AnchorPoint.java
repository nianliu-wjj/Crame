package io.nianliu.crema.core.geom;

/**
 * 九向锚点枚举（八向边界 + 中心），用于弹层定位与对齐计算。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public enum AnchorPoint {
    TOP_LEFT(0.0, 0.0),
    TOP_CENTER(0.5, 0.0),
    TOP_RIGHT(1.0, 0.0),
    CENTER_LEFT(0.0, 0.5),
    CENTER(0.5, 0.5),
    CENTER_RIGHT(1.0, 0.5),
    BOTTOM_LEFT(0.0, 1.0),
    BOTTOM_CENTER(0.5, 1.0),
    BOTTOM_RIGHT(1.0, 1.0);

    private final double fx;
    private final double fy;

    AnchorPoint(double fx, double fy) {
        this.fx = fx;
        this.fy = fy;
    }

    /** 返回锚点在给定矩形上的坐标。 */
    public Point resolveOn(Rect rect) {
        return new Point(rect.x() + rect.width() * fx, rect.y() + rect.height() * fy);
    }

    /** 计算将尺寸为 popupSize 的浮层锚定到目标点时的左上角偏移。 */
    public Point alignOrigin(Point anchorPos, Size popupSize) {
        return new Point(anchorPos.x() - popupSize.width() * fx, anchorPos.y() - popupSize.height() * fy);
    }

    /** 垂直翻转锚点（用于视口底部溢出自动翻转）。 */
    public AnchorPoint flipVertical() {
        return switch (this) {
            case TOP_LEFT -> BOTTOM_LEFT;
            case TOP_CENTER -> BOTTOM_CENTER;
            case TOP_RIGHT -> BOTTOM_RIGHT;
            case BOTTOM_LEFT -> TOP_LEFT;
            case BOTTOM_CENTER -> TOP_CENTER;
            case BOTTOM_RIGHT -> TOP_RIGHT;
            default -> this;
        };
    }

    /** 水平翻转锚点（用于视口左右溢出或 RTL 自动翻转）。 */
    public AnchorPoint flipHorizontal() {
        return switch (this) {
            case TOP_LEFT -> TOP_RIGHT;
            case TOP_RIGHT -> TOP_LEFT;
            case CENTER_LEFT -> CENTER_RIGHT;
            case CENTER_RIGHT -> CENTER_LEFT;
            case BOTTOM_LEFT -> BOTTOM_RIGHT;
            case BOTTOM_RIGHT -> BOTTOM_LEFT;
            default -> this;
        };
    }
}
