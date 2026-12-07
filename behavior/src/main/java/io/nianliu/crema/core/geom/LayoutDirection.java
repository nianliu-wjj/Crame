package io.nianliu.crema.core.geom;

/**
 * 布局与书写方向（从左到右 / 从右到左）。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public enum LayoutDirection {
    LTR,
    RTL;

    public boolean isRtl() {
        return this == RTL;
    }

    /**
     * 在容器边界内按方向镜像子元素 X 坐标。
     *
     * @param containerX     容器左边界
     * @param containerWidth 容器宽度
     * @param childRelX      LTR 模式下子元素相对容器左边的偏移
     * @param childWidth     子元素宽度
     * @return 实际安排的 X 坐标
     */
    public double arrangeX(double containerX, double containerWidth, double childRelX, double childWidth) {
        if (this == RTL) {
            return containerX + containerWidth - childRelX - childWidth;
        }
        return containerX + childRelX;
    }
}
