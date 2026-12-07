package io.nianliu.crema.core.geom;

/**
 * 窗口安全区与系统栏 Insets 模型（兼容桌面标题栏及移动状态栏/刘海/输入法区域）。
 *
 * @param systemBars    系统栏（状态栏/导航栏/标题栏）占用区域
 * @param displayCutout 屏幕刘海/异形屏避让区域
 * @param ime           软键盘/输入法占用区域
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record SafeArea(Insets systemBars, Insets displayCutout, Insets ime) {

    /** 无安全区遮挡。 */
    public static final SafeArea NONE = new SafeArea(Insets.ZERO, Insets.ZERO, Insets.ZERO);

    public SafeArea {
        systemBars = systemBars != null ? systemBars : Insets.ZERO;
        displayCutout = displayCutout != null ? displayCutout : Insets.ZERO;
        ime = ime != null ? ime : Insets.ZERO;
    }

    /** 合并所有避让区域得到有效安全区边距。 */
    public Insets effectiveInsets() {
        return systemBars.max(displayCutout).max(ime);
    }

    /** 将窗口边界缩减到安全内容区域。 */
    public Rect applyTo(Rect windowBounds) {
        return windowBounds.deflate(effectiveInsets());
    }
}
