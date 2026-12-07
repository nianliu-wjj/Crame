package io.nianliu.crema.core.render;

import io.nianliu.crema.core.Color;
import io.nianliu.crema.core.geom.CornerRadii;
import io.nianliu.crema.core.geom.Rect;
import io.nianliu.crema.core.text.TextStyle;

import java.awt.image.BufferedImage;
import java.util.List;

/**
 * 密封显示列表操作指令接口，与 Java2D / Skia / NativeFramePacket (opcodes 1~24) 保持穷尽 switch 对齐。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public sealed interface DisplayListOp permits
        DisplayListOp.FillRectOp,
        DisplayListOp.FillRoundedRectOp,
        DisplayListOp.StrokeRectOp,
        DisplayListOp.StrokeRoundedRectOp,
        DisplayListOp.DrawLineOp,
        DisplayListOp.DrawArcOp,
        FillPolygonOp,
        FillPathOp,
        DisplayListOp.StrokePathOp,
        DisplayListOp.DrawTextOp,
        ImageOp,
        DisplayListOp.LinearGradientOp,
        RadialGradientOp,
        DisplayListOp.ConicGradientOp,
        DisplayListOp.BoxShadowOp,
        DisplayListOp.BackdropBlurOp,
        DisplayListOp.PushClipOp,
        DisplayListOp.PushRoundedClipOp,
        DisplayListOp.PopClipOp,
        DisplayListOp.PushOpacityOp,
        DisplayListOp.PopOpacityOp,
        DisplayListOp.PushTranslateOp,
        PushRotateOp,
        DisplayListOp.PushScaleOp,
        DisplayListOp.PopTransformOp,
        DisplayListOp.PushBlendModeOp,
        DisplayListOp.PopBlendModeOp {

    /** 返回对应 NativeFramePacket 协议操作码。 */
    int opcode();

    record FillRectOp(Rect rect, Color color) implements DisplayListOp {
        @Override public int opcode() { return 1; }
    }

    record FillRoundedRectOp(Rect rect, CornerRadii radii, Color color) implements DisplayListOp {
        @Override public int opcode() { return 2; }
    }

    record StrokeRectOp(Rect rect, Color color, double strokeWidth) implements DisplayListOp {
        @Override public int opcode() { return 3; }
    }

    record StrokeRoundedRectOp(Rect rect, CornerRadii radii, Color color, double strokeWidth) implements DisplayListOp {
        @Override public int opcode() { return 4; }
    }

    record DrawLineOp(double x1, double y1, double x2, double y2, Color color, double strokeWidth) implements DisplayListOp {
        @Override public int opcode() { return 5; }
    }

    record DrawArcOp(Rect bounds, double startAngleDeg, double sweepAngleDeg, Color color, double strokeWidth, boolean filled) implements DisplayListOp {
        @Override public int opcode() { return 6; }
    }

    record StrokePathOp(PathData path, Color color, double strokeWidth) implements DisplayListOp {
        @Override public int opcode() { return 9; }
    }

    record DrawTextOp(String text, double x, double y, TextStyle style, double maxWidth) implements DisplayListOp {
        @Override public int opcode() { return 10; }
    }

    record LinearGradientOp(Rect rect, CornerRadii radii, double x1, double y1, double x2, double y2, List<GradientStop> stops) implements DisplayListOp {
        @Override public int opcode() { return 12; }
    }

    record ConicGradientOp(Rect rect, CornerRadii radii, double cx, double cy, double startAngleDeg, List<GradientStop> stops) implements DisplayListOp {
        @Override public int opcode() { return 14; }
    }

    record BoxShadowOp(Rect rect, CornerRadii radii, ShadowSpec shadow) implements DisplayListOp {
        @Override public int opcode() { return 15; }
    }

    record BackdropBlurOp(Rect rect, CornerRadii radii, double blurRadius, Color tint) implements DisplayListOp {
        @Override public int opcode() { return 16; }
    }

    record PushClipOp(Rect clip) implements DisplayListOp {
        @Override public int opcode() { return 17; }
    }

    record PushRoundedClipOp(Rect clip, CornerRadii radii) implements DisplayListOp {
        @Override public int opcode() { return 18; }
    }

    record PopClipOp() implements DisplayListOp {
        public static final PopClipOp INSTANCE = new PopClipOp();
        @Override public int opcode() { return 19; }
    }

    record PushOpacityOp(double opacity) implements DisplayListOp {
        @Override public int opcode() { return 20; }
    }

    record PopOpacityOp() implements DisplayListOp {
        public static final PopOpacityOp INSTANCE = new PopOpacityOp();
        @Override public int opcode() { return 21; }
    }

    record PushTranslateOp(double dx, double dy) implements DisplayListOp {
        @Override public int opcode() { return 22; }
    }

    record PushScaleOp(double sx, double sy, double pivotX, double pivotY) implements DisplayListOp {
        @Override public int opcode() { return 24; }
    }

    record PopTransformOp() implements DisplayListOp {
        public static final PopTransformOp INSTANCE = new PopTransformOp();
        @Override public int opcode() { return 25; }
    }

    record PushBlendModeOp(BlendMode mode) implements DisplayListOp {
        @Override public int opcode() { return 26; }
    }

    record PopBlendModeOp() implements DisplayListOp {
        public static final PopBlendModeOp INSTANCE = new PopBlendModeOp();
        @Override public int opcode() { return 27; }
    }
}
