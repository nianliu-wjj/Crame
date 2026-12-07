package io.nianliu.crema.core.render;

import io.nianliu.crema.core.geom.Rect;

import java.awt.image.BufferedImage;

/**
 * 渲染后端 SPI（Java2D 光栅、并行 Java2D、Skia CPU 光栅、Skia Metal/GPU 及原生桥均实现该接口）。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public interface Renderer extends AutoCloseable {

    /** 后端名称（如 java2d / java2d-parallel / skia-raster / skia-gpu / native-bridge）。 */
    String name();

    /** 是否具备 GPU 硬件加速能力。 */
    boolean supportsGpu();

    /**
     * 将显示列表光栅化到目标离屏 ARGB 图像并返回。
     *
     * @param displayList 待执行显示列表
     * @param width       逻辑宽度
     * @param height      逻辑高度
     * @param scale       DPI 缩放因子
     * @param damage      局部脏区（为 null 或空时渲染整帧）
     * @return 渲染结果图像（物理像素尺寸为 ceil(width*scale) × ceil(height*scale)）
     */
    BufferedImage renderToImage(DisplayList displayList, int width, int height, double scale, Rect damage);

    /** 默认整帧无局部脏区离屏渲染。 */
    default BufferedImage renderToImage(DisplayList displayList, int width, int height, double scale) {
        return renderToImage(displayList, width, height, scale, null);
    }

    @Override
    default void close() {}
}
