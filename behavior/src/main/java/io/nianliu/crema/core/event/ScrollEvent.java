package io.nianliu.crema.core.event;

import io.nianliu.crema.core.geom.Point;

/**
 * 滚轮/触控板滚动事件。
 *
 * @param position  事件位置（逻辑坐标）
 * @param deltaX    水平滚动增量（像素）
 * @param deltaY    垂直滚动增量（像素，正值向下滚）
 * @param modifiers 修饰键掩码（如 Ctrl+滚轮触发缩放）
 * @param precise   是否来自触控板平滑滚动（false 表示离散滚轮档位）
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record ScrollEvent(
        Point position,
        double deltaX,
        double deltaY,
        int modifiers,
        boolean precise
) {

    public static ScrollEvent of(double x, double y, double deltaX, double deltaY) {
        return new ScrollEvent(new Point(x, y), deltaX, deltaY, 0, false);
    }

    public boolean isCtrlDown() {
        return (modifiers & PointerEvent.MOD_CTRL) != 0;
    }

    public boolean isShiftDown() {
        return (modifiers & PointerEvent.MOD_SHIFT) != 0;
    }
}
