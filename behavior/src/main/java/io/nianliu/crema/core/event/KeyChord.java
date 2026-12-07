package io.nianliu.crema.core.event;

import java.awt.event.KeyEvent;

/**
 * 组合键定义（物理键码 + 修饰键掩码），支持字符串解析（如 {@code "Ctrl+Shift+P"} / {@code "Primary+S"}）。
 *
 * @param keyCode   虚拟键码（VK_*）
 * @param modifiers 修饰键位掩码
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record KeyChord(int keyCode, int modifiers) {

    public static KeyChord of(int keyCode, int modifiers) {
        return new KeyChord(keyCode, modifiers);
    }

    public static KeyChord of(int keyCode) {
        return new KeyChord(keyCode, 0);
    }

    /**
     * 解析可读快捷键表达式（例如 {@code "Ctrl+K"}、{@code "Primary+Shift+P"}、{@code "Escape"}）。
     */
    public static KeyChord parse(String spec) {
        if (spec == null || spec.isBlank()) {
            throw new IllegalArgumentException("KeyChord 表达式不能为空");
        }
        String[] parts = spec.trim().split("\\+");
        int mods = 0;
        int code = 0;
        boolean isMac = System.getProperty("os.name", "").toLowerCase().contains("mac");
        for (String raw : parts) {
            String token = raw.trim().toUpperCase();
            switch (token) {
                case "CTRL", "CONTROL" -> mods |= PointerEvent.MOD_CTRL;
                case "SHIFT" -> mods |= PointerEvent.MOD_SHIFT;
                case "ALT", "OPTION" -> mods |= PointerEvent.MOD_ALT;
                case "META", "CMD", "COMMAND", "SUPER" -> mods |= PointerEvent.MOD_META;
                case "PRIMARY", "SECONDARY", "MOD" -> mods |= (isMac ? PointerEvent.MOD_META : PointerEvent.MOD_CTRL);
                case "ENTER", "RETURN" -> code = KeyEvent.VK_ENTER;
                case "ESC", "ESCAPE" -> code = KeyEvent.VK_ESCAPE;
                case "TAB" -> code = KeyEvent.VK_TAB;
                case "SPACE" -> code = KeyEvent.VK_SPACE;
                case "BACKSPACE" -> code = KeyEvent.VK_BACK_SPACE;
                case "DELETE", "DEL" -> code = KeyEvent.VK_DELETE;
                case "UP", "ARROWUP" -> code = KeyEvent.VK_UP;
                case "DOWN", "ARROWDOWN" -> code = KeyEvent.VK_DOWN;
                case "LEFT", "ARROWLEFT" -> code = KeyEvent.VK_LEFT;
                case "RIGHT", "ARROWRIGHT" -> code = KeyEvent.VK_RIGHT;
                case "HOME" -> code = KeyEvent.VK_HOME;
                case "END" -> code = KeyEvent.VK_END;
                case "PAGEUP" -> code = KeyEvent.VK_PAGE_UP;
                case "PAGEDOWN" -> code = KeyEvent.VK_PAGE_DOWN;
                default -> {
                    if (token.length() == 1) {
                        code = KeyEvent.getExtendedKeyCodeForChar(token.charAt(0));
                    } else if (token.startsWith("F") && token.length() <= 3) {
                        int fn = Integer.parseInt(token.substring(1));
                        code = KeyEvent.VK_F1 + (fn - 1);
                    } else {
                        throw new IllegalArgumentException("无法识别的按键名: " + raw);
                    }
                }
            }
        }
        return new KeyChord(code, mods);
    }

    /** 格式化为菜单或快捷键提示显示文本。 */
    public String formatDisplay() {
        StringBuilder sb = new StringBuilder();
        if ((modifiers & PointerEvent.MOD_CTRL) != 0) sb.append("Ctrl+");
        if ((modifiers & PointerEvent.MOD_META) != 0) sb.append("Cmd+");
        if ((modifiers & PointerEvent.MOD_ALT) != 0) sb.append("Alt+");
        if ((modifiers & PointerEvent.MOD_SHIFT) != 0) sb.append("Shift+");
        sb.append(KeyEvent.getKeyText(keyCode));
        return sb.toString();
    }
}
