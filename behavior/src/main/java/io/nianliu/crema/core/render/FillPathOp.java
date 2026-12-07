package io.nianliu.crema.core.render;

import io.nianliu.crema.core.Color;

/**
 * 填充矢量路径图元操作（操作码 8）。
 *
 * @param path  矢量路径数据
 * @param color 填充颜色
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record FillPathOp(PathData path, Color color) implements DisplayListOp {
    @Override
    public int opcode() {
        return 8;
    }
}
