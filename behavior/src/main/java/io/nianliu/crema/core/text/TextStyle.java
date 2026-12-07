package io.nianliu.crema.core.text;

import io.nianliu.crema.core.Color;

/**
 * 文本样式不可变值对象，统一承载字体族、字号、字重、斜体、行高、字距、颜色及装饰。
 *
 * @param fontFamily    字体族（为空时由主题默认字体栈解析）
 * @param fontSize      字号（逻辑像素）
 * @param fontWeight    字重（100~900，常规 400、半粗 600、粗体 700）
 * @param italic        是否斜体
 * @param lineHeight    绝对行高（<= 0 时自动按字号 1.4 倍推导）
 * @param letterSpacing 字距（逻辑像素）
 * @param color         文本颜色
 * @param underline     是否带下划线
 * @param strikethrough 是否带删除线
 * @param align         水平对齐方式
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record TextStyle(
        String fontFamily,
        double fontSize,
        int fontWeight,
        boolean italic,
        double lineHeight,
        double letterSpacing,
        Color color,
        boolean underline,
        boolean strikethrough,
        Align align
) {

    /** 文本水平对齐枚举。 */
    public enum Align { START, LEFT, CENTER, RIGHT, END }

    /** 默认正文样式。 */
    public static final TextStyle DEFAULT = new TextStyle(
            "SansSerif", 14.0, 400, false, 20.0, 0.0, Color.hex("#242424"), false, false, Align.START
    );

    public TextStyle {
        fontFamily = (fontFamily == null || fontFamily.isBlank()) ? "SansSerif" : fontFamily;
        fontSize = fontSize > 0 ? fontSize : 14.0;
        fontWeight = Math.max(100, Math.min(900, fontWeight));
        lineHeight = lineHeight > 0 ? lineHeight : Math.round(fontSize * 1.42);
        color = color != null ? color : Color.hex("#242424");
        align = align != null ? align : Align.START;
    }

    public boolean isBold() {
        return fontWeight >= 600;
    }

    public TextStyle withColor(Color newColor) {
        return new TextStyle(fontFamily, fontSize, fontWeight, italic, lineHeight, letterSpacing, newColor, underline, strikethrough, align);
    }

    public TextStyle withSize(double newSize) {
        return new TextStyle(fontFamily, newSize, fontWeight, italic, Math.round(newSize * 1.42), letterSpacing, color, underline, strikethrough, align);
    }

    public TextStyle withSize(double newSize, double newLineHeight) {
        return new TextStyle(fontFamily, newSize, fontWeight, italic, newLineHeight, letterSpacing, color, underline, strikethrough, align);
    }

    public TextStyle withWeight(int newWeight) {
        return new TextStyle(fontFamily, fontSize, newWeight, italic, lineHeight, letterSpacing, color, underline, strikethrough, align);
    }

    public TextStyle withFontFamily(String family) {
        return new TextStyle(family, fontSize, fontWeight, italic, lineHeight, letterSpacing, color, underline, strikethrough, align);
    }

    public TextStyle withItalic(boolean newItalic) {
        return new TextStyle(fontFamily, fontSize, fontWeight, newItalic, lineHeight, letterSpacing, color, underline, strikethrough, align);
    }

    public TextStyle withAlign(Align newAlign) {
        return new TextStyle(fontFamily, fontSize, fontWeight, italic, lineHeight, letterSpacing, color, underline, strikethrough, newAlign);
    }

    public TextStyle withUnderline(boolean newUnderline) {
        return new TextStyle(fontFamily, fontSize, fontWeight, italic, lineHeight, letterSpacing, color, newUnderline, strikethrough, align);
    }

    public TextStyle withStrikethrough(boolean newStrike) {
        return new TextStyle(fontFamily, fontSize, fontWeight, italic, lineHeight, letterSpacing, color, underline, newStrike, align);
    }

    public TextStyle withLetterSpacing(double spacing) {
        return new TextStyle(fontFamily, fontSize, fontWeight, italic, lineHeight, spacing, color, underline, strikethrough, align);
    }
}
