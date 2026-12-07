package io.nianliu.crema.core.text;

import java.util.List;

/**
 * 文本测量与断行 SPI（由 style 层 AWT/Skia 测量器提供具体实现，避免 behavior 反向依赖 style）。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public interface TextMeasurer {

    /** 测量单行文本尺寸与基线度量。 */
    TextMetrics measure(String text, TextStyle style);

    /** 计算给定文本在指定索引处的光标 X 偏移量。 */
    double caretX(String text, TextStyle style, int charIndex);

    /** 根据点击 X 坐标反向命中最近的字符偏移量。 */
    int hitTestIndex(String text, TextStyle style, double x);

    /** 按最大宽度进行自动断行（支持无空格中文与单词边界）。 */
    List<String> wrapLines(String text, TextStyle style, double maxWidth);

    /** 按最大宽度与省略号截断文本（grapheme/代理对安全）。 */
    String ellipsize(String text, TextStyle style, double maxWidth);

    /**
     * 轻量级默认回退测量器（在未注入平台测量器或纯核心单元测试时使用）。
     */
    TextMeasurer FALLBACK = new TextMeasurer() {
        @Override
        public TextMetrics measure(String text, TextStyle style) {
            TextStyle s = style != null ? style : TextStyle.DEFAULT;
            double ascent = s.fontSize() * 0.82;
            double descent = s.fontSize() * 0.18;
            double leading = Math.max(0.0, s.lineHeight() - s.fontSize());
            if (text == null || text.isEmpty()) {
                return new TextMetrics(0.0, s.lineHeight(), ascent, descent, leading);
            }
            double w = 0.0;
            int i = 0;
            while (i < text.length()) {
                int cp = text.codePointAt(i);
                int charCount = Character.charCount(cp);
                w += isWideChar(cp) ? s.fontSize() : s.fontSize() * 0.58;
                if (i + charCount < text.length()) {
                    w += s.letterSpacing();
                }
                i += charCount;
            }
            return new TextMetrics(w, s.lineHeight(), ascent, descent, leading);
        }

        @Override
        public double caretX(String text, TextStyle style, int charIndex) {
            if (text == null || text.isEmpty() || charIndex <= 0) {
                return 0.0;
            }
            int idx = Math.min(charIndex, text.length());
            return measure(text.substring(0, idx), style).width();
        }

        @Override
        public int hitTestIndex(String text, TextStyle style, double x) {
            if (text == null || text.isEmpty() || x <= 0.0) {
                return 0;
            }
            double acc = 0.0;
            int i = 0;
            TextStyle s = style != null ? style : TextStyle.DEFAULT;
            while (i < text.length()) {
                int cp = text.codePointAt(i);
                int cc = Character.charCount(cp);
                double cw = (isWideChar(cp) ? s.fontSize() : s.fontSize() * 0.58) + s.letterSpacing();
                if (x < acc + cw * 0.5) {
                    return i;
                }
                acc += cw;
                i += cc;
            }
            return text.length();
        }

        @Override
        public List<String> wrapLines(String text, TextStyle style, double maxWidth) {
            if (text == null || text.isEmpty()) {
                return List.of("");
            }
            if (!Double.isFinite(maxWidth) || maxWidth <= 0) {
                return List.of(text.split("\n", -1));
            }
            java.util.List<String> result = new java.util.ArrayList<>();
            for (String para : text.split("\n", -1)) {
                if (para.isEmpty()) {
                    result.add("");
                    continue;
                }
                StringBuilder cur = new StringBuilder();
                int i = 0;
                while (i < para.length()) {
                    int cp = para.codePointAt(i);
                    int cc = Character.charCount(cp);
                    String next = cur + para.substring(i, i + cc);
                    if (!cur.isEmpty() && measure(next, style).width() > maxWidth) {
                        result.add(cur.toString());
                        cur.setLength(0);
                    }
                    cur.append(para, i, i + cc);
                    i += cc;
                }
                result.add(cur.toString());
            }
            return result;
        }

        @Override
        public String ellipsize(String text, TextStyle style, double maxWidth) {
            if (text == null || text.isEmpty() || !Double.isFinite(maxWidth)) {
                return text == null ? "" : text;
            }
            if (measure(text, style).width() <= maxWidth) {
                return text;
            }
            String ellipsis = "…";
            double ellW = measure(ellipsis, style).width();
            double budget = Math.max(0.0, maxWidth - ellW);
            int idx = hitTestIndex(text, style, budget);
            // 避免切断代理对
            if (idx > 0 && idx < text.length() && Character.isLowSurrogate(text.charAt(idx))) {
                idx--;
            }
            return text.substring(0, Math.max(0, idx)) + ellipsis;
        }

        private static boolean isWideChar(int cp) {
            return (cp >= 0x2E80 && cp <= 0x9FFF)
                    || (cp >= 0xF900 && cp <= 0xFAFF)
                    || (cp >= 0xFF00 && cp <= 0xFFEF)
                    || (cp >= 0x1F300 && cp <= 0x1FAFF);
        }
    };
}
