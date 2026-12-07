package io.nianliu.crema.core.render;

/**
 * 绕锚点旋转变换入栈操作（操作码 23）。
 *
 * @param radians 顺时针旋转弧度
 * @param pivotX  旋转中心 X
 * @param pivotY  旋转中心 Y
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record PushRotateOp(double radians, double pivotX, double pivotY) implements DisplayListOp {
    @Override
    public int opcode() {
        return 23;
    }
}
