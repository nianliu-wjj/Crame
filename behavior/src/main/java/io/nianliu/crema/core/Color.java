package io.nianliu.crema.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 不可变 ARGB 颜色值对象。
 * <p>
 * 支持 HEX、RGB/RGBA、HSL、OKLCH 颜色空间转换以及 sRGB 线性插值、OKLab 感知均匀混合、
 * Fluent 2 强调色对比度派生等能力。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class Color {

    private static final Logger log = LoggerFactory.getLogger(Color.class);

    public static final Color TRANSPARENT = new Color(0x00000000);
    public static final Color BLACK = new Color(0xFF000000);
    public static final Color WHITE = new Color(0xFFFFFFFF);
    public static final Color RED = new Color(0xFFFF0000);
    public static final Color GREEN = new Color(0xFF00FF00);
    public static final Color BLUE = new Color(0xFF0000FF);

    private final int argb;

    private Color(int argb) {
        this.argb = argb;
    }

    /** 通过打包的 32 位 ARGB 整数构建颜色。 */
    public static Color argb(int argb) {
        return new Color(argb);
    }

    /** 通过不透明 RGB (0~255) 构建颜色。 */
    public static Color rgb(int r, int g, int b) {
        return rgba(r, g, b, 255);
    }

    /** 通过 RGBA (0~255) 构建颜色。 */
    public static Color rgba(int r, int g, int b, int a) {
        int cr = clampByte(r);
        int cg = clampByte(g);
        int cb = clampByte(b);
        int ca = clampByte(a);
        return new Color((ca << 24) | (cr << 16) | (cg << 8) | cb);
    }

    /** 通过 RGB (0~255) 与浮点透明度 (0.0~1.0) 构建颜色。 */
    public static Color rgba(int r, int g, int b, double alpha) {
        return rgba(r, g, b, (int) Math.round(clamp01(alpha) * 255.0));
    }

    /** 通过浮点 RGBA (0.0~1.0) 构建颜色。 */
    public static Color rgbaFloat(double r, double g, double b, double a) {
        return rgba(
                (int) Math.round(clamp01(r) * 255.0),
                (int) Math.round(clamp01(g) * 255.0),
                (int) Math.round(clamp01(b) * 255.0),
                (int) Math.round(clamp01(a) * 255.0)
        );
    }

    /**
     * 解析十六进制颜色字符串，支持 {@code #RGB}、{@code #RGBA}、{@code #RRGGBB}、{@code #RRGGBBAA}（允许省略前导 #）。
     *
     * @param hex 十六进制字符串
     * @return 解析后的颜色
     */
    public static Color hex(String hex) {
        if (hex == null || hex.isBlank()) {
            log.warn("解析 HEX 颜色收到空字符串，已回退为透明色");
            return TRANSPARENT;
        }
        String s = hex.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        try {
            return switch (s.length()) {
                case 3 -> {
                    int r = Integer.parseInt(s.substring(0, 1), 16) * 17;
                    int g = Integer.parseInt(s.substring(1, 2), 16) * 17;
                    int b = Integer.parseInt(s.substring(2, 3), 16) * 17;
                    yield rgb(r, g, b);
                }
                case 4 -> {
                    int r = Integer.parseInt(s.substring(0, 1), 16) * 17;
                    int g = Integer.parseInt(s.substring(1, 2), 16) * 17;
                    int b = Integer.parseInt(s.substring(2, 3), 16) * 17;
                    int a = Integer.parseInt(s.substring(3, 4), 16) * 17;
                    yield rgba(r, g, b, a);
                }
                case 6 -> {
                    int rgb = Integer.parseInt(s, 16);
                    yield new Color(0xFF000000 | rgb);
                }
                case 8 -> {
                    long val = Long.parseLong(s, 16);
                    int r = (int) ((val >> 24) & 0xFF);
                    int g = (int) ((val >> 16) & 0xFF);
                    int b = (int) ((val >> 8) & 0xFF);
                    int a = (int) (val & 0xFF);
                    yield rgba(r, g, b, a);
                }
                default -> {
                    log.warn("非法 HEX 颜色格式: {}, 回退为黑色", hex);
                    yield BLACK;
                }
            };
        } catch (NumberFormatException e) {
            log.error("HEX 颜色数值解析异常: {}", hex, e);
            return BLACK;
        }
    }

    /**
     * 通过 HSL 色相构建颜色。
     *
     * @param h 色相角度（0~360）
     * @param s 饱和度（0.0~1.0）
     * @param l 亮度（0.0~1.0）
     * @param a 透明度（0.0~1.0）
     */
    public static Color hsl(double h, double s, double l, double a) {
        double hue = ((h % 360.0) + 360.0) % 360.0;
        double sat = clamp01(s);
        double light = clamp01(l);
        double c = (1.0 - Math.abs(2.0 * light - 1.0)) * sat;
        double x = c * (1.0 - Math.abs((hue / 60.0) % 2.0 - 1.0));
        double m = light - c / 2.0;
        double r1, g1, b1;
        if (hue < 60) { r1 = c; g1 = x; b1 = 0; }
        else if (hue < 120) { r1 = x; g1 = c; b1 = 0; }
        else if (hue < 180) { r1 = 0; g1 = c; b1 = x; }
        else if (hue < 240) { r1 = 0; g1 = x; b1 = c; }
        else if (hue < 300) { r1 = x; g1 = 0; b1 = c; }
        else { r1 = c; g1 = 0; b1 = x; }
        return rgbaFloat(r1 + m, g1 + m, b1 + m, a);
    }

    /**
     * 通过 OKLCH 感知均匀色彩空间转换为 sRGB（含固定色域裁剪算法），用于 Tailwind v4 / UnoCSS wind4 色板。
     *
     * @param l     亮度 L（0.0~1.0）
     * @param c     彩度 C（通常 0.0~0.4）
     * @param hDeg  色相角 H（度，0~360）
     * @param alpha 透明度（0.0~1.0）
     * @return 对应的 sRGB 颜色
     */
    public static Color oklch(double l, double c, double hDeg, double alpha) {
        double rad = Math.toRadians(hDeg);
        double a = c * Math.cos(rad);
        double b = c * Math.sin(rad);
        return oklab(l, a, b, alpha);
    }

    /** 不透明 OKLCH 快捷工厂。 */
    public static Color oklch(double l, double c, double hDeg) {
        return oklch(l, c, hDeg, 1.0);
    }

    /**
     * 通过 OKLab 空间坐标转换为 sRGB（采用 Björn Ottosson 标准逆矩阵与 sRGB 伽马编码）。
     */
    public static Color oklab(double L, double a, double b, double alpha) {
        double l_ = L + 0.3963377774 * a + 0.2158037573 * b;
        double m_ = L - 0.1055613458 * a - 0.0638541728 * b;
        double s_ = L - 0.0894841775 * a - 1.2914855480 * b;

        double l = l_ * l_ * l_;
        double m = m_ * m_ * m_;
        double s = s_ * s_ * s_;

        double linR = +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s;
        double linG = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s;
        double linB = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s;

        return rgbaFloat(linearToSrgb(linR), linearToSrgb(linG), linearToSrgb(linB), alpha);
    }

    /** 转换当前颜色到 OKLab 坐标 {@code [L, a, b]}。 */
    public double[] toOklab() {
        double r = srgbToLinear(red() / 255.0);
        double g = srgbToLinear(green() / 255.0);
        double b = srgbToLinear(blue() / 255.0);

        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);

        return new double[]{
                0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        };
    }

    public int argb() { return argb; }

    public int alpha() { return (argb >>> 24) & 0xFF; }

    public int red() { return (argb >>> 16) & 0xFF; }

    public int green() { return (argb >>> 8) & 0xFF; }

    public int blue() { return argb & 0xFF; }

    public double alphaFloat() { return alpha() / 255.0; }

    public boolean isTransparent() { return alpha() == 0; }

    public boolean isOpaque() { return alpha() == 255; }

    /** 返回修改透明度（0.0~1.0）后的新颜色。 */
    public Color withAlpha(double alpha) {
        return withAlphaByte((int) Math.round(clamp01(alpha) * 255.0));
    }

    /** 返回修改字节透明度（0~255）后的新颜色。 */
    public Color withAlphaByte(int alphaByte) {
        int a = clampByte(alphaByte);
        return new Color((a << 24) | (argb & 0x00FFFFFF));
    }

    /** 乘算透明度系数（用于透明度层叠加）。 */
    public Color multiplyAlpha(double factor) {
        return withAlpha(alphaFloat() * clamp01(factor));
    }

    /** sRGB 线性插值混合（与 Fluent 视觉插值兼容）。 */
    public Color mix(Color other, double t) {
        double f = clamp01(t);
        double inv = 1.0 - f;
        int r = (int) Math.round(red() * inv + other.red() * f);
        int g = (int) Math.round(green() * inv + other.green() * f);
        int b = (int) Math.round(blue() * inv + other.blue() * f);
        int a = (int) Math.round(alpha() * inv + other.alpha() * f);
        return rgba(r, g, b, a);
    }

    /** OKLab 感知均匀颜色混合（对齐 Tailwind {@code color-mix(in oklab, ...)}）。 */
    public Color mixOklab(Color other, double t) {
        double f = clamp01(t);
        double inv = 1.0 - f;
        double[] c1 = this.toOklab();
        double[] c2 = other.toOklab();
        double L = c1[0] * inv + c2[0] * f;
        double a = c1[1] * inv + c2[1] * f;
        double b = c1[2] * inv + c2[2] * f;
        double alpha = this.alphaFloat() * inv + other.alphaFloat() * f;
        return oklab(L, a, b, alpha);
    }

    /** 按 WCAG 2.1 计算相对亮度（0.0~1.0）。 */
    public double relativeLuminance() {
        double r = srgbToLinear(red() / 255.0);
        double g = srgbToLinear(green() / 255.0);
        double b = srgbToLinear(blue() / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    /** 计算 HSL 亮度（0.0~1.0），用于 Fluent 2 强调色对比判断。 */
    public double lightness() {
        double r = red() / 255.0;
        double g = green() / 255.0;
        double b = blue() / 255.0;
        double max = Math.max(r, Math.max(g, b));
        double min = Math.min(r, Math.min(g, b));
        return (max + min) * 0.5;
    }

    /** 按 Fluent 2 规范派生强调色上的前景色（亮度 > 0.6 返回黑色，否则白色）。 */
    public Color onAccentContrast() {
        return lightness() > 0.6 ? BLACK : WHITE;
    }

    /** 转换为 java.awt.Color。 */
    public java.awt.Color toAwtColor() {
        return new java.awt.Color(argb, true);
    }

    /** 输出十六进制表示（不透明输出 #RRGGBB，半透明输出 #RRGGBBAA）。 */
    public String toHex() {
        if (isOpaque()) {
            return String.format("#%02X%02X%02X", red(), green(), blue());
        }
        return String.format("#%02X%02X%02X%02X", red(), green(), blue(), alpha());
    }

    private static double srgbToLinear(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double linearToSrgb(double c) {
        double clamped = clamp01(c);
        return clamped <= 0.0031308
                ? 12.92 * clamped
                : 1.055 * Math.pow(clamped, 1.0 / 2.4) - 0.055;
    }

    private static int clampByte(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static double clamp01(double v) {
        if (Double.isNaN(v)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, v));
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Color c && argb == c.argb);
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(argb);
    }

    @Override
    public String toString() {
        return "Color(" + toHex() + ")";
    }
}
