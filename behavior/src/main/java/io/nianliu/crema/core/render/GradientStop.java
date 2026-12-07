package io.nianliu.crema.core.render;

import io.nianliu.crema.core.Color;

/**
 * 渐变色标（偏移 0.0~1.0 与颜色）。
 *
 * @param offset 色标位置（0.0~1.0）
 * @param color  色标颜色
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record GradientStop(float offset, Color color) {

    public GradientStop {
        offset = Math.max(0.0f, Math.min(1.0f, offset));
        color = color != null ? color : Color.TRANSPARENT;
    }
}
