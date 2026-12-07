package io.nianliu.crema.core.event;

import io.nianliu.crema.core.geom.Point;

/**
 * 统一指针输入事件模型（覆盖鼠标、触控板与触摸点）。
 *
 * @param kind       事件类型（MOVE/ENTER/LEAVE/DOWN/UP/CANCEL）
 * @param position   窗口逻辑坐标
 * @param button     鼠标按键（0=无，1=左键，2=中键，3=右键）
 * @param clickCount 连击计数（1=单击，2=双击，3=三击）
 * @param modifiers  修饰键位掩码
 * @param pressure   压感强度（0.0~1.0）
 * @param pointerId  指针/触点标识
 * @param timestampNanos 纳秒级事件时间戳（用于计算输入到上屏延迟）
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record PointerEvent(
        Kind kind,
        Point position,
        int button,
        int clickCount,
        int modifiers,
        double pressure,
        int pointerId,
        long timestampNanos
) {

    public enum Kind { MOVE, ENTER, LEAVE, DOWN, UP, CANCEL }

    public static final int MOD_SHIFT = 1;
    public static final int MOD_CTRL = 1 << 1;
    public static final int MOD_ALT = 1 << 2;
    public static final int MOD_META = 1 << 3;

    public static final int BUTTON_NONE = 0;
    public static final int BUTTON_LEFT = 1;
    public static final int BUTTON_MIDDLE = 2;
    public static final int BUTTON_RIGHT = 3;

    public static PointerEvent of(Kind kind, double x, double y, int button, int clickCount, int modifiers) {
        return new PointerEvent(kind, new Point(x, y), button, clickCount, modifiers, 1.0, 0, System.nanoTime());
    }

    public static PointerEvent move(double x, double y) {
        return of(Kind.MOVE, x, y, BUTTON_NONE, 0, 0);
    }

    public static PointerEvent down(double x, double y) {
        return of(Kind.DOWN, x, y, BUTTON_LEFT, 1, 0);
    }

    public static PointerEvent up(double x, double y) {
        return of(Kind.UP, x, y, BUTTON_LEFT, 1, 0);
    }

    public boolean isLeftButton() { return button == BUTTON_LEFT; }

    public boolean isRightButton() { return button == BUTTON_RIGHT; }

    public boolean isShiftDown() { return (modifiers & MOD_SHIFT) != 0; }

    public boolean isCtrlDown() { return (modifiers & MOD_CTRL) != 0; }

    public boolean isAltDown() { return (modifiers & MOD_ALT) != 0; }

    public boolean isMetaDown() { return (modifiers & MOD_META) != 0; }

    public PointerEvent withPosition(Point newPos) {
        return new PointerEvent(kind, newPos, button, clickCount, modifiers, pressure, pointerId, timestampNanos);
    }
}
