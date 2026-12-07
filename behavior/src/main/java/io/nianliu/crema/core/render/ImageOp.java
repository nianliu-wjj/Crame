package io.nianliu.crema.core.render;

import io.nianliu.crema.core.geom.CornerRadii;
import io.nianliu.crema.core.geom.Rect;

import java.awt.image.BufferedImage;

/**
 * 图像绘制图元操作（操作码 11），支持圆角裁剪、object-fit 适配与透明度。
 *
 * @param image   已解码图像缓冲
 * @param dest    目标绘制矩形
 * @param radii   可选圆角裁剪
 * @param fit     适配模式（FILL/CONTAIN/COVER/NONE/SCALE_DOWN）
 * @param opacity 不透明度（0.0~1.0）
 * @param nearest 是否采用最近邻插值（像素风图像）
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record ImageOp(
        BufferedImage image,
        Rect dest,
        CornerRadii radii,
        ImageFit fit,
        double opacity,
        boolean nearest
) implements DisplayListOp {

    public ImageOp {
        radii = radii != null ? radii : CornerRadii.ZERO;
        fit = fit != null ? fit : ImageFit.FILL;
        opacity = Math.max(0.0, Math.min(1.0, opacity));
    }

    @Override
    public int opcode() {
        return 11;
    }
}
