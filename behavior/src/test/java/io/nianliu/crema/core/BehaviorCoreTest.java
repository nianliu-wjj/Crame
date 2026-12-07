package io.nianliu.crema.core;

import io.nianliu.crema.core.a11y.A11yAccessibleBridge;
import io.nianliu.crema.core.a11y.A11yTree;
import io.nianliu.crema.core.a11y.Role;
import io.nianliu.crema.core.a11y.Semantics;
import io.nianliu.crema.core.a11y.State;
import io.nianliu.crema.core.geom.AnchorPoint;
import io.nianliu.crema.core.geom.Constraints;
import io.nianliu.crema.core.geom.CornerRadii;
import io.nianliu.crema.core.geom.Insets;
import io.nianliu.crema.core.geom.LayoutDirection;
import io.nianliu.crema.core.geom.Length;
import io.nianliu.crema.core.geom.Point;
import io.nianliu.crema.core.geom.Rect;
import io.nianliu.crema.core.geom.SafeArea;
import io.nianliu.crema.core.geom.Size;
import io.nianliu.crema.core.render.DamageTracker;
import io.nianliu.crema.core.render.DisplayList;
import io.nianliu.crema.core.render.PaintContext;
import io.nianliu.crema.core.render.PathData;
import io.nianliu.crema.core.render.ShadowSpec;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 阶段 2 核心基座单元测试：覆盖几何、Color (含 OKLCH/OKLab)、响应式、Element 树、显示列表、脏区与无障碍树。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
class BehaviorCoreTest {

    @Test
    void testGeometryAndSafeAreaAndAnchor() {
        Rect r1 = new Rect(10, 20, 100, 50);
        assertTrue(r1.contains(10, 20));
        assertFalse(r1.contains(110, 20));
        assertEquals(new Rect(14, 24, 92, 42), r1.deflate(Insets.all(4)));

        CornerRadii clamped = CornerRadii.all(100).clamp(40, 20);
        assertEquals(10.0, clamped.topLeft(), 1e-6);

        SafeArea sa = new SafeArea(Insets.of(28, 0, 16, 0), Insets.of(32, 0, 0, 0), Insets.ZERO);
        assertEquals(new Rect(0, 32, 400, 752), sa.applyTo(new Rect(0, 0, 400, 800)));

        Point anchor = AnchorPoint.BOTTOM_LEFT.resolveOn(r1);
        assertEquals(new Point(10, 70), anchor);
        assertEquals(AnchorPoint.TOP_LEFT, AnchorPoint.BOTTOM_LEFT.flipVertical());
        assertEquals(40.0, Length.rem(2.5).resolve(200, 16.0), 1e-6);
    }

    @Test
    void testColorHexOklchAndOklabMix() {
        Color fluentBlue = Color.hex("#005FB8");
        assertEquals(0, fluentBlue.red());
        assertEquals(95, fluentBlue.green());
        assertEquals(184, fluentBlue.blue());
        assertEquals(Color.WHITE, fluentBlue.onAccentContrast());

        Color lightAccent = Color.hex("#60CDFF");
        assertEquals(Color.BLACK, lightAccent.onAccentContrast());

        // Tailwind v4 blue-500: oklch(0.623 0.214 259.815) -> 接近 #2B7FFF
        Color twBlue500 = Color.oklch(0.623, 0.214, 259.815);
        assertTrue(twBlue500.blue() > 200);
        assertTrue(twBlue500.red() < 100);

        Color mixed = Color.RED.mixOklab(Color.BLUE, 0.5);
        assertEquals(255, mixed.alpha());
        assertNotEquals(Color.RED, mixed);
        assertNotEquals(Color.BLUE, mixed);
    }

    @Test
    void testReactiveSignalsBatchDerivedScope() {
        Signal<Integer> count = Signal.of(1);
        Derived<Integer> doubled = Derived.of(() -> count.get() * 2);
        DerivedRwSignal<String> asText = DerivedRwSignal.from(count, String::valueOf, Integer::parseInt);

        AtomicInteger effectRuns = new AtomicInteger();
        try (ReactiveScope scope = new ReactiveScope()) {
            scope.run(() -> Effect.create(() -> {
                doubled.get();
                effectRuns.incrementAndGet();
            }));
            assertEquals(1, effectRuns.get());

            ReactiveRuntime.batch(() -> {
                count.set(2);
                count.set(3);
                count.set(4);
            });
            assertEquals(8, doubled.get());
            assertEquals(2, effectRuns.get(), "batch 内多次变更应合并为一次 Effect 刷新");

            asText.set("10");
            assertEquals(10, count.get());
            assertEquals(20, doubled.get());
        }
        // Scope 释放后 Effect 不再触发
        int before = effectRuns.get();
        count.set(99);
        assertEquals(before, effectRuns.get());
    }

    @Test
    void testElementTreeCacheZIndexContextAndHitTest() {
        ContextKey<String> themeKey = ContextKey.of("themeName", "default");
        Element root = new BoxElement("root").size(400, 300).provideContext(themeKey, "fluent-dark");
        Element low = new BoxElement("low").size(100, 100).zIndex(1);
        Element high = new BoxElement("high").size(100, 100).zIndex(10);
        root.addChild(high).addChild(low);

        assertEquals("fluent-dark", low.findContext(themeKey));

        Size measured = root.measure(Constraints.loose(800, 600));
        assertEquals(new Size(400, 300), measured);
        root.arrange(new Rect(0, 0, 400, 300));

        // 同一位置命中 zIndex 更高的元素
        Element hit = root.hitTest(new Point(50, 50));
        assertSame(high, hit);

        // RTL 方向继承
        root.layoutDirection(LayoutDirection.RTL);
        assertEquals(LayoutDirection.RTL, low.effectiveLayoutDirection());

        // 显示列表与状态栈平衡
        DisplayList dl = new DisplayList();
        PaintContext ctx = new PaintContext(dl, null, new Rect(0, 0, 400, 300));
        root.paint(ctx);
        assertTrue(ctx.isBalanced());
        assertFalse(dl.isEmpty());
    }

    @Test
    void testDamageTrackerAndA11yBridge() {
        DamageTracker tracker = new DamageTracker();
        Rect vp = new Rect(0, 0, 1000, 1000);
        tracker.commitFrame(vp);
        assertFalse(tracker.isDirty());

        tracker.addDamage(new Rect(0, 0, 100, 100));
        tracker.addDamage(new Rect(200, 200, 50, 50));
        Rect dmg = tracker.resolveDamageBounds(vp, 1);
        assertEquals(new Rect(0, 0, 250, 250), dmg);

        // 超过 60% 阈值退化全帧
        tracker.addDamage(new Rect(0, 0, 900, 800));
        assertEquals(vp, tracker.resolveDamageBounds(vp, 1));

        // A11y 树与模态隔离
        Element root = new BoxElement("win");
        Element normal = new BoxElement("bg");
        Element modal = new BoxElement("dlg") {
            @Override
            public Semantics buildSemantics() {
                return Semantics.of(Role.DIALOG, "确认对话框").addState(State.MODAL).addState(State.FOCUSED);
            }
        };
        root.addChild(normal).addChild(modal);
        A11yTree tree = A11yTree.build(root);
        assertEquals(1, tree.root().children().size());
        assertEquals(modal.uniqueId(), tree.focusedNodeId());

        A11yAccessibleBridge bridge = new A11yAccessibleBridge();
        bridge.updateTree(tree);
        bridge.announce("保存成功", Semantics.LiveRegion.POLITE);
        assertEquals(1, bridge.announcements().size());
        assertNotNull(A11yAccessibleBridge.wrap(tree.root()).getAccessibleContext());
    }

    private static class BoxElement extends Element {
        BoxElement(String name) {
            debugName(name);
        }

        @Override
        protected void paintSelf(PaintContext ctx) {
            ctx.drawShadow(bounds(), CornerRadii.all(4), ShadowSpec.drop(2, 4, Color.rgba(0, 0, 0, 0.2)));
            ctx.fillRoundedRect(bounds(), 4, Color.hex("#005FB8"));
            ctx.fillPath(new PathData().addRect(bounds().x(), bounds().y(), 10, 10), Color.WHITE);
        }
    }
}
