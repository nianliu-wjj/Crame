package io.nianliu.crema.core.event;

/**
 * 统一键盘事件模型（对齐 AWT {@link java.awt.event.KeyEvent} 物理键码并携带字符输入与修饰键）。
 *
 * @param kind           事件类型（DOWN/UP/CHAR）
 * @param keyCode        物理虚拟键码（对应 {@link java.awt.event.KeyEvent} VK_*）
 * @param keyChar        实际字符（非字符键为 {@code '\0'}）
 * @param modifiers      修饰键位掩码（同 {@link PointerEvent}）
 * @param repeat         是否为长按自动重复事件
 * @param timestampNanos 纳秒级事件时间戳
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record KeyEvent(
        Kind kind,
        int keyCode,
        char keyChar,
        int modifiers,
        boolean repeat,
        long timestampNanos
) {

    public enum Kind { DOWN, UP, CHAR }

    public static KeyEvent down(int keyCode, int modifiers) {
        return new KeyEvent(Kind.DOWN, keyCode, '\0', modifiers, false, System.nanoTime());
    }

    public static KeyEvent down(int keyCode) {
        return down(keyCode, 0);
    }

    public static KeyEvent up(int keyCode, int modifiers) {
        return new KeyEvent(Kind.UP, keyCode, '\0', modifiers, false, System.nanoTime());
    }

    public static KeyEvent typed(char ch, int modifiers) {
        return new KeyEvent(Kind.CHAR, 0, ch, modifiers, false, System.nanoTime());
    }

    public static KeyEvent typed(char ch) {
        return typed(ch, 0);
    }

    public boolean isShiftDown() { return (modifiers & PointerEvent.MOD_SHIFT) != 0; }

    public boolean isCtrlDown() { return (modifiers & PointerEvent.MOD_CTRL) != 0; }

    public boolean isAltDown() { return (modifiers & PointerEvent.MOD_ALT) != 0; }

    public boolean isMetaDown() { return (modifiers & PointerEvent.MOD_META) != 0; }

    /** 跨平台主快捷键修饰键（macOS 为 Meta/Cmd，Windows/Linux 为 Ctrl）。 */
    public boolean isPrimaryShortcutDown() {
        String os = System.getProperty("os.name", "").toLowerCase();
        return os.contains("mac") ? isMetaDown() : isCtrlDown();
    }

    public KeyChord toChord() {
        return new KeyChord(keyCode, modifiers);
    }
}
