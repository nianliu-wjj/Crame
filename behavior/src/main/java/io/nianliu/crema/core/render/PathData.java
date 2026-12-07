package io.nianliu.crema.core.render;

import io.nianliu.crema.core.geom.CornerRadii;
import io.nianliu.crema.core.geom.Rect;

import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 后端无关的矢量路径数据模型，支持直线、二次/三次贝塞尔曲线、圆角、凹角（反向圆角）以及转换为 AWT {@link Path2D}。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class PathData {

    /** 路径填充规则。 */
    public enum FillRule { NON_ZERO, EVEN_ODD }

    /** 路径段命令类型。 */
    public enum Verb { MOVE_TO, LINE_TO, QUAD_TO, CUBIC_TO, CLOSE }

    /** 单条路径段。 */
    public record Segment(Verb verb, double[] coords) {}

    private final List<Segment> segments = new ArrayList<>();
    private FillRule fillRule = FillRule.NON_ZERO;

    public PathData fillRule(FillRule rule) {
        if (rule != null) {
            this.fillRule = rule;
        }
        return this;
    }

    public FillRule fillRule() {
        return fillRule;
    }

    public PathData moveTo(double x, double y) {
        segments.add(new Segment(Verb.MOVE_TO, new double[]{x, y}));
        return this;
    }

    public PathData lineTo(double x, double y) {
        segments.add(new Segment(Verb.LINE_TO, new double[]{x, y}));
        return this;
    }

    public PathData quadTo(double cx, double cy, double x, double y) {
        segments.add(new Segment(Verb.QUAD_TO, new double[]{cx, cy, x, y}));
        return this;
    }

    public PathData cubicTo(double c1x, double c1y, double c2x, double c2y, double x, double y) {
        segments.add(new Segment(Verb.CUBIC_TO, new double[]{c1x, c1y, c2x, c2y, x, y}));
        return this;
    }

    public PathData close() {
        segments.add(new Segment(Verb.CLOSE, new double[0]));
        return this;
    }

    /** 添加矩形子路径。 */
    public PathData addRect(double x, double y, double w, double h) {
        return moveTo(x, y).lineTo(x + w, y).lineTo(x + w, y + h).lineTo(x, y + h).close();
    }

    /** 添加带四角圆角的矩形子路径。 */
    public PathData addRoundedRect(Rect rect, CornerRadii radii) {
        CornerRadii r = radii.clamp(rect.width(), rect.height());
        double x = rect.x(), y = rect.y(), w = rect.width(), h = rect.height();
        double k = 0.5522847498307936; // 圆弧三次贝塞尔逼近常数
        moveTo(x + r.topLeft(), y);
        lineTo(x + w - r.topRight(), y);
        if (r.topRight() > 0) {
            cubicTo(x + w - r.topRight() * (1 - k), y, x + w, y + r.topRight() * (1 - k), x + w, y + r.topRight());
        }
        lineTo(x + w, y + h - r.bottomRight());
        if (r.bottomRight() > 0) {
            cubicTo(x + w, y + h - r.bottomRight() * (1 - k), x + w - r.bottomRight() * (1 - k), y + h, x + w - r.bottomRight(), y + h);
        }
        lineTo(x + r.bottomLeft(), y + h);
        if (r.bottomLeft() > 0) {
            cubicTo(x + r.bottomLeft() * (1 - k), y + h, x, y + h - r.bottomLeft() * (1 - k), x, y + h - r.bottomLeft());
        }
        lineTo(x, y + r.topLeft());
        if (r.topLeft() > 0) {
            cubicTo(x, y + r.topLeft() * (1 - k), x + r.topLeft() * (1 - k), y, x + r.topLeft(), y);
        }
        return close();
    }

    /** 添加圆形子路径。 */
    public PathData addCircle(double cx, double cy, double radius) {
        return addRoundedRect(new Rect(cx - radius, cy - radius, radius * 2, radius * 2), CornerRadii.all(radius));
    }

    /**
     * 构造反向挖圆角（凹角）路径（对标 CPUI {@code round-corners-inverse}），常用于窗口外框与标签页底部平滑过渡。
     */
    public static PathData inverseRoundedRect(Rect outer, CornerRadii radii) {
        PathData path = new PathData().fillRule(FillRule.EVEN_ODD);
        path.addRect(outer.x(), outer.y(), outer.width(), outer.height());
        path.addRoundedRect(outer, radii);
        return path;
    }

    public List<Segment> segments() {
        return Collections.unmodifiableList(segments);
    }

    public boolean isEmpty() {
        return segments.isEmpty();
    }

    /** 计算路径包围盒（按控制点保守估算）。 */
    public Rect bounds() {
        if (segments.isEmpty()) {
            return Rect.ZERO;
        }
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        boolean found = false;
        for (Segment s : segments) {
            double[] c = s.coords();
            for (int i = 0; i + 1 < c.length; i += 2) {
                minX = Math.min(minX, c[i]);
                maxX = Math.max(maxX, c[i]);
                minY = Math.min(minY, c[i + 1]);
                maxY = Math.max(maxY, c[i + 1]);
                found = true;
            }
        }
        return found ? Rect.fromLTRB(minX, minY, maxX, maxY) : Rect.ZERO;
    }

    /** 转换为 Java2D {@link Path2D.Double} 供光栅化使用。 */
    public Path2D.Double toAwtPath() {
        Path2D.Double path = new Path2D.Double(
                fillRule == FillRule.EVEN_ODD ? Path2D.WIND_EVEN_ODD : Path2D.WIND_NON_ZERO
        );
        for (Segment seg : segments) {
            double[] c = seg.coords();
            switch (seg.verb()) {
                case MOVE_TO -> path.moveTo(c[0], c[1]);
                case LINE_TO -> path.lineTo(c[0], c[1]);
                case QUAD_TO -> path.quadTo(c[0], c[1], c[2], c[3]);
                case CUBIC_TO -> path.curveTo(c[0], c[1], c[2], c[3], c[4], c[5]);
                case CLOSE -> path.closePath();
            }
        }
        return path;
    }
}
