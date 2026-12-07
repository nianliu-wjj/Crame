package io.nianliu.crema.core;

import java.awt.Cursor;

/**
 * 标准鼠标光标样式枚举，并支持映射到 AWT 系统光标。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public enum CursorStyle {
    DEFAULT(Cursor.DEFAULT_CURSOR),
    POINTER(Cursor.HAND_CURSOR),
    TEXT(Cursor.TEXT_CURSOR),
    MOVE(Cursor.MOVE_CURSOR),
    CROSSHAIR(Cursor.CROSSHAIR_CURSOR),
    WAIT(Cursor.WAIT_CURSOR),
    NOT_ALLOWED(Cursor.DEFAULT_CURSOR),
    RESIZE_EW(Cursor.E_RESIZE_CURSOR),
    RESIZE_NS(Cursor.N_RESIZE_CURSOR),
    RESIZE_NWSE(Cursor.NW_RESIZE_CURSOR),
    RESIZE_NESW(Cursor.NE_RESIZE_CURSOR),
    GRAB(Cursor.HAND_CURSOR),
    GRABBING(Cursor.MOVE_CURSOR);

    private final int awtType;

    CursorStyle(int awtType) {
        this.awtType = awtType;
    }

    /** 获取对应的 AWT 预设光标。 */
    public Cursor toAwtCursor() {
        return Cursor.getPredefinedCursor(awtType);
    }
}
