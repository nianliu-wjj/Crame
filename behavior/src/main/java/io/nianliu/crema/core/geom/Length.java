package io.nianliu.crema.core.geom;

/**
 * 三态逻辑长度模型（自动、逻辑像素、百分比、Rem 相对根字号）。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public sealed interface Length permits Length.Auto, Length.Px, Length.Percent, Length.Rem {

    /** 自动尺寸。 */
    Auto AUTO = new Auto();

    static Px px(double value) { return new Px(value); }

    /** 百分比（0.0 ~ 1.0 表示 0% ~ 100%）。 */
    static Percent percent(double fraction) { return new Percent(fraction); }

    /** 相对根字号 rem 倍数（默认 1rem = 16px）。 */
    static Rem rem(double value) { return new Rem(value); }

    /** 在给定参考尺寸与根字号下解析实际像素值；Auto 或无界百分比返回 {@link Double#NaN}。 */
    default double resolve(double referencePx, double rootFontSizePx) {
        return switch (this) {
            case Auto ignored -> Double.NaN;
            case Px p -> p.value();
            case Percent pct -> Double.isFinite(referencePx) ? referencePx * pct.fraction() : Double.NaN;
            case Rem r -> r.value() * rootFontSizePx;
        };
    }

    record Auto() implements Length {}

    record Px(double value) implements Length {}

    record Percent(double fraction) implements Length {}

    record Rem(double value) implements Length {}
}
