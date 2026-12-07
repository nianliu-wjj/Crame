package io.nianliu.crema.core.render;

import io.nianliu.crema.core.Color;

/**
 * 单层阴影描述（支持外阴影、内阴影与扩散半径，对齐 Fluent 2 Elevation 与 Tailwind 多层阴影/Ring）。
 *
 * @param offsetX      水平偏移
 * @param offsetY      垂直偏移
 * @param blurRadius   模糊半径
 * @param spreadRadius 扩散半径
 * @param color        阴影颜色
 * @param inset        是否内阴影
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record ShadowSpec(
        double offsetX,
        double offsetY,
        double blurRadius,
        double spreadRadius,
        Color color,
        boolean inset
) {

    public ShadowSpec {
        blurRadius = Math.max(0.0, blurRadius);
        color = color != null ? color : Color.rgba(0, 0, 0, 0.15);
    }

    public static ShadowSpec drop(double offsetY, double blurRadius, Color color) {
        return new ShadowSpec(0.0, offsetY, blurRadius, 0.0, color, false);
    }

    public static ShadowSpec ring(double spreadRadius, Color color) {
        return new ShadowSpec(0.0, 0.0, 0.0, spreadRadius, color, false);
    }

    public static ShadowSpec inset(double offsetY, double blurRadius, Color color) {
        return new ShadowSpec(0.0, offsetY, blurRadius, 0.0, color, true);
    }
}
