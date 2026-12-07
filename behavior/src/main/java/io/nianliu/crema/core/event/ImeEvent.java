package io.nianliu.crema.core.event;

/**
 * 输入法（IME）预编辑与提交事件模型。
 *
 * @param kind         类型（PREEDIT/COMMIT/CANCEL）
 * @param text         预编辑文本或已提交文本
 * @param caretOffset  预编辑串内的光标偏移
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record ImeEvent(Kind kind, String text, int caretOffset) {

    public enum Kind { PREEDIT, COMMIT, CANCEL }

    public static ImeEvent preedit(String text, int caretOffset) {
        return new ImeEvent(Kind.PREEDIT, text != null ? text : "", Math.max(0, caretOffset));
    }

    public static ImeEvent commit(String text) {
        return new ImeEvent(Kind.COMMIT, text != null ? text : "", text != null ? text.length() : 0);
    }

    public static ImeEvent cancel() {
        return new ImeEvent(Kind.CANCEL, "", 0);
    }
}
