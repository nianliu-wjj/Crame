package io.nianliu.crema.core.render;

import io.nianliu.crema.core.Color;

/**
 * 填充多边形图元操作（操作码 7）。
 *
 * @param xs    顶点 X 坐标数组
 * @param ys    顶点 Y 坐标数组
 * @param color 填充颜色
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record FillPolygonOp(double[] xs, double[] ys, Color color) implements DisplayListOp {
    @Override
    public int opcode() {
        return 7;
    }
}
