package io.nianliu.crema.core.render;

import io.nianliu.crema.core.geom.CornerRadii;
import io.nianliu.crema.core.geom.Rect;

import java.util.List;

/**
 * 径向渐变绘制图元操作（操作码 13）。
 *
 * @param rect   绘制区域
 * @param radii  可选圆角
 * @param cx     圆心 X
 * @param cy     圆心 Y
 * @param radius 渐变半径
 * @param stops  色标列表
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record RadialGradientOp(
        Rect rect,
        CornerRadii radii,
        double cx,
        double cy,
        double radius,
        List<GradientStop> stops
) implements DisplayListOp {

    public RadialGradientOp {
        radii = radii != null ? radii : CornerRadii.ZERO;
        radius = Math.max(0.001, radius);
        stops = stops != null ? List.copyOf(stops) : List.of();
    }

    @Override
    public int opcode() {
        return 13;
    }
}
