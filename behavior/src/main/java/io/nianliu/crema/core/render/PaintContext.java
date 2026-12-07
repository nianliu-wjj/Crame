package io.nianliu.crema.core.render;

import io.nianliu.crema.core.Color;
import io.nianliu.crema.core.geom.CornerRadii;
import io.nianliu.crema.core.geom.Rect;
import io.nianliu.crema.core.text.TextMeasurer;
import io.nianliu.crema.core.text.TextStyle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Objects;

/**
 * 声明式与低层绘制上下文，将组件绘制调用录制为 {@link DisplayList} 指令，
 * 并维护视口裁剪与状态栈深度平衡校验。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class PaintContext {

    private static final Logger log = LoggerFactory.getLogger(PaintContext.class);

    private final DisplayList displayList;
    private final TextMeasurer textMeasurer;
    private Rect viewport;
    private int clipDepth;
    private int opacityDepth;
    private int transformDepth;
    private int blendDepth;

    public PaintContext(DisplayList displayList, TextMeasurer textMeasurer, Rect viewport) {
        this.displayList = Objects.requireNonNull(displayList, "displayList 不能为空");
        this.textMeasurer = textMeasurer != null ? textMeasurer : TextMeasurer.FALLBACK;
        this.viewport = viewport;
    }

    public PaintContext(DisplayList displayList) {
        this(displayList, TextMeasurer.FALLBACK, null);
    }

    public DisplayList displayList() {
        return displayList;
    }

    public TextMeasurer textMeasurer() {
        return textMeasurer;
    }

    public Rect viewport() {
        return viewport;
    }

    public void setViewport(Rect viewport) {
        this.viewport = viewport;
    }

    /** 填充矩形（带视口裁剪）。 */
    public void fillRect(Rect rect, Color color) {
        if (rect == null || rect.isEmpty() || color == null || color.isTransparent()) {
            return;
        }
        if (transformDepth == 0 && !DisplayList.isVisible(rect, viewport)) {
            displayList.recordCulled();
            return;
        }
        displayList.add(new DisplayListOp.FillRectOp(rect, color));
    }

    public void fillRect(double x, double y, double w, double h, Color color) {
        fillRect(new Rect(x, y, w, h), color);
    }

    /** 填充圆角矩形。 */
    public void fillRoundedRect(Rect rect, CornerRadii radii, Color color) {
        if (rect == null || rect.isEmpty() || color == null || color.isTransparent()) {
            return;
        }
        if (transformDepth == 0 && !DisplayList.isVisible(rect, viewport)) {
            displayList.recordCulled();
            return;
        }
        if (radii == null || radii.isZero()) {
            displayList.add(new DisplayListOp.FillRectOp(rect, color));
        } else {
            displayList.add(new DisplayListOp.FillRoundedRectOp(rect, radii, color));
        }
    }

    public void fillRoundedRect(Rect rect, double radius, Color color) {
        fillRoundedRect(rect, CornerRadii.all(radius), color);
    }

    /** 绘制矩形描边。 */
    public void strokeRect(Rect rect, Color color, double strokeWidth) {
        if (rect == null || rect.isEmpty() || color == null || color.isTransparent() || strokeWidth <= 0) {
            return;
        }
        displayList.add(new DisplayListOp.StrokeRectOp(rect, color, strokeWidth));
    }

    /** 绘制圆角矩形描边。 */
    public void strokeRoundedRect(Rect rect, CornerRadii radii, Color color, double strokeWidth) {
        if (rect == null || rect.isEmpty() || color == null || color.isTransparent() || strokeWidth <= 0) {
            return;
        }
        if (radii == null || radii.isZero()) {
            displayList.add(new DisplayListOp.StrokeRectOp(rect, color, strokeWidth));
        } else {
            displayList.add(new DisplayListOp.StrokeRoundedRectOp(rect, radii, color, strokeWidth));
        }
    }

    public void strokeRoundedRect(Rect rect, double radius, Color color, double strokeWidth) {
        strokeRoundedRect(rect, CornerRadii.all(radius), color, strokeWidth);
    }

    /** 绘制线段。 */
    public void drawLine(double x1, double y1, double x2, double y2, Color color, double strokeWidth) {
        if (color == null || color.isTransparent() || strokeWidth <= 0) {
            return;
        }
        displayList.add(new DisplayListOp.DrawLineOp(x1, y1, x2, y2, color, strokeWidth));
    }

    /** 绘制圆弧或扇形。 */
    public void drawArc(Rect bounds, double startAngleDeg, double sweepAngleDeg, Color color, double strokeWidth, boolean filled) {
        if (bounds == null || bounds.isEmpty() || color == null || color.isTransparent()) {
            return;
        }
        displayList.add(new DisplayListOp.DrawArcOp(bounds, startAngleDeg, sweepAngleDeg, color, strokeWidth, filled));
    }

    /** 填充圆形。 */
    public void fillCircle(double cx, double cy, double radius, Color color) {
        if (radius <= 0) {
            return;
        }
        Rect r = new Rect(cx - radius, cy - radius, radius * 2.0, radius * 2.0);
        fillRoundedRect(r, CornerRadii.all(radius), color);
    }

    /** 描边圆形。 */
    public void strokeCircle(double cx, double cy, double radius, Color color, double strokeWidth) {
        if (radius <= 0) {
            return;
        }
        Rect r = new Rect(cx - radius, cy - radius, radius * 2.0, radius * 2.0);
        strokeRoundedRect(r, CornerRadii.all(radius), color, strokeWidth);
    }

    /** 填充凸/普通多边形。 */
    public void fillPolygon(double[] xs, double[] ys, Color color) {
        if (xs == null || ys == null || xs.length < 3 || xs.length != ys.length || color == null || color.isTransparent()) {
            return;
        }
        displayList.add(new FillPolygonOp(xs.clone(), ys.clone(), color));
    }

    /** 填充任意矢量路径。 */
    public void fillPath(PathData path, Color color) {
        if (path == null || path.isEmpty() || color == null || color.isTransparent()) {
            return;
        }
        displayList.add(new FillPathOp(path, color));
    }

    /** 描边任意矢量路径。 */
    public void strokePath(PathData path, Color color, double strokeWidth) {
        if (path == null || path.isEmpty() || color == null || color.isTransparent() || strokeWidth <= 0) {
            return;
        }
        displayList.add(new DisplayListOp.StrokePathOp(path, color, strokeWidth));
    }

    /** 绘制凹角（反向圆角）遮罩，常用于圆角窗口边角修补。 */
    public void fillInverseRoundedCorners(Rect outer, CornerRadii radii, Color color) {
        if (outer == null || outer.isEmpty() || radii == null || radii.isZero()) {
            return;
        }
        fillPath(PathData.inverseRoundedRect(outer, radii), color);
    }

    /** 绘制单行文本。 */
    public void drawText(String text, double x, double y, TextStyle style, double maxWidth) {
        if (text == null || text.isEmpty()) {
            return;
        }
        TextStyle s = style != null ? style : TextStyle.DEFAULT;
        if (s.color().isTransparent()) {
            return;
        }
        displayList.add(new DisplayListOp.DrawTextOp(text, x, y, s, maxWidth));
    }

    public void drawText(String text, double x, double y, TextStyle style) {
        drawText(text, x, y, style, Double.POSITIVE_INFINITY);
    }

    /** 绘制图像。 */
    public void drawImage(BufferedImage image, Rect dest, CornerRadii radii, ImageFit fit, double opacity, boolean nearest) {
        if (image == null || dest == null || dest.isEmpty() || opacity <= 0.0) {
            return;
        }
        displayList.add(new ImageOp(image, dest, radii, fit, opacity, nearest));
    }

    public void drawImage(BufferedImage image, Rect dest) {
        drawImage(image, dest, CornerRadii.ZERO, ImageFit.FILL, 1.0, false);
    }

    /** 绘制线性渐变填充。 */
    public void fillLinearGradient(Rect rect, CornerRadii radii, double x1, double y1, double x2, double y2, List<GradientStop> stops) {
        if (rect == null || rect.isEmpty() || stops == null || stops.size() < 2) {
            return;
        }
        displayList.add(new DisplayListOp.LinearGradientOp(rect, radii != null ? radii : CornerRadii.ZERO, x1, y1, x2, y2, List.copyOf(stops)));
    }

    /** 绘制径向渐变填充。 */
    public void fillRadialGradient(Rect rect, CornerRadii radii, double cx, double cy, double radius, List<GradientStop> stops) {
        if (rect == null || rect.isEmpty() || stops == null || stops.size() < 2) {
            return;
        }
        displayList.add(new RadialGradientOp(rect, radii, cx, cy, radius, stops));
    }

    /** 绘制锥形渐变填充。 */
    public void fillConicGradient(Rect rect, CornerRadii radii, double cx, double cy, double startAngleDeg, List<GradientStop> stops) {
        if (rect == null || rect.isEmpty() || stops == null || stops.size() < 2) {
            return;
        }
        displayList.add(new DisplayListOp.ConicGradientOp(rect, radii != null ? radii : CornerRadii.ZERO, cx, cy, startAngleDeg, List.copyOf(stops)));
    }

    /** 绘制单层阴影。 */
    public void drawShadow(Rect rect, CornerRadii radii, ShadowSpec shadow) {
        if (rect == null || rect.isEmpty() || shadow == null || shadow.color().isTransparent()) {
            return;
        }
        displayList.add(new DisplayListOp.BoxShadowOp(rect, radii != null ? radii : CornerRadii.ZERO, shadow));
    }

    /** 绘制多层阴影列表（对齐 Tailwind 多层 box-shadow / ring）。 */
    public void drawShadows(Rect rect, CornerRadii radii, List<ShadowSpec> shadows) {
        if (shadows == null || shadows.isEmpty()) {
            return;
        }
        for (ShadowSpec spec : shadows) {
            drawShadow(rect, radii, spec);
        }
    }

    /** 绘制背景模糊材质区域（Acrylic/Mica/Blur）。 */
    public void drawBackdropBlur(Rect rect, CornerRadii radii, double blurRadius, Color tint) {
        if (rect == null || rect.isEmpty()) {
            return;
        }
        displayList.add(new DisplayListOp.BackdropBlurOp(rect, radii != null ? radii : CornerRadii.ZERO, Math.max(0.0, blurRadius), tint));
    }

    /** 绘制 Fluent 2 标准的双层键盘焦点环（外环 2px + 内环 1px）。 */
    public void drawFocusRing(Rect rect, CornerRadii radii, Color outerColor, Color innerColor) {
        if (rect == null || rect.isEmpty()) {
            return;
        }
        Rect outerRect = rect.inflate(2.0, 2.0);
        CornerRadii outerRadii = radii != null
                ? new CornerRadii(radii.topLeft() + 2, radii.topRight() + 2, radii.bottomRight() + 2, radii.bottomLeft() + 2)
                : CornerRadii.all(4.0);
        strokeRoundedRect(outerRect, outerRadii, outerColor, 2.0);
        strokeRoundedRect(rect.inflate(0.5, 0.5), radii != null ? radii : CornerRadii.all(4.0), innerColor, 1.0);
    }

    public void pushClip(Rect clip) {
        clipDepth++;
        displayList.add(new DisplayListOp.PushClipOp(clip));
    }

    public void pushRoundedClip(Rect clip, CornerRadii radii) {
        clipDepth++;
        displayList.add(new DisplayListOp.PushRoundedClipOp(clip, radii != null ? radii : CornerRadii.ZERO));
    }

    public void popClip() {
        if (clipDepth <= 0) {
            log.warn("PaintContext.popClip 调用不平衡，已忽略");
            return;
        }
        clipDepth--;
        displayList.add(DisplayListOp.PopClipOp.INSTANCE);
    }

    public void pushOpacity(double opacity) {
        opacityDepth++;
        displayList.add(new DisplayListOp.PushOpacityOp(Math.max(0.0, Math.min(1.0, opacity))));
    }

    public void popOpacity() {
        if (opacityDepth <= 0) {
            log.warn("PaintContext.popOpacity 调用不平衡，已忽略");
            return;
        }
        opacityDepth--;
        displayList.add(DisplayListOp.PopOpacityOp.INSTANCE);
    }

    public void pushTranslate(double dx, double dy) {
        transformDepth++;
        displayList.add(new DisplayListOp.PushTranslateOp(dx, dy));
    }

    public void pushRotate(double radians, double pivotX, double pivotY) {
        transformDepth++;
        displayList.add(new PushRotateOp(radians, pivotX, pivotY));
    }

    public void pushScale(double sx, double sy, double pivotX, double pivotY) {
        transformDepth++;
        displayList.add(new DisplayListOp.PushScaleOp(sx, sy, pivotX, pivotY));
    }

    public void popTransform() {
        if (transformDepth <= 0) {
            log.warn("PaintContext.popTransform 调用不平衡，已忽略");
            return;
        }
        transformDepth--;
        displayList.add(DisplayListOp.PopTransformOp.INSTANCE);
    }

    public void pushBlendMode(BlendMode mode) {
        blendDepth++;
        displayList.add(new DisplayListOp.PushBlendModeOp(mode != null ? mode : BlendMode.SRC_OVER));
    }

    public void popBlendMode() {
        if (blendDepth <= 0) {
            log.warn("PaintContext.popBlendMode 调用不平衡，已忽略");
            return;
        }
        blendDepth--;
        displayList.add(DisplayListOp.PopBlendModeOp.INSTANCE);
    }

    /** 校验帧末状态栈是否完全平衡。 */
    public boolean isBalanced() {
        return clipDepth == 0 && opacityDepth == 0 && transformDepth == 0 && blendDepth == 0;
    }
}
