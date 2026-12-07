package io.nianliu.crema.core.text;

/**
 * 文本测量度量结果（含尺寸与字体基线信息）。
 *
 * @param width   文本总宽度
 * @param height  文本总高度
 * @param ascent  基线上行高度
 * @param descent 基线下行深度
 * @param leading 行间额外间距
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record TextMetrics(double width, double height, double ascent, double descent, double leading) {

    public static final TextMetrics ZERO = new TextMetrics(0.0, 0.0, 0.0, 0.0, 0.0);

    /** 基线距顶部的推荐位置（支持文本墨迹居中与基线对齐）。 */
    public double baselineOffset() {
        return ascent + leading * 0.5;
    }
}
