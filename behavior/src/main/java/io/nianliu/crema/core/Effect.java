package io.nianliu.crema.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * 响应式副作用（对标 Floem Effect / Vue watchEffect）。
 * <p>
 * 创建时立即执行一次并自动收集读取到的所有 Signal/Derived 依赖；
 * 任一依赖变更时自动重新执行，并在重跑或销毁前触发清理回调。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class Effect implements ReactiveRuntime.Observer, Subscription {

    private static final Logger log = LoggerFactory.getLogger(Effect.class);

    private final Runnable effectBody;
    private final boolean highPriority;
    private Runnable pendingCleanup;
    private boolean disposed;

    private Effect(Runnable effectBody, boolean highPriority) {
        this.effectBody = Objects.requireNonNull(effectBody, "effectBody 不能为空");
        this.highPriority = highPriority;
        ReactiveScope scope = ReactiveRuntime.currentScope();
        if (scope != null) {
            scope.track(this);
        }
        execute();
    }

    /** 创建普通优先级副作用。 */
    public static Effect create(Runnable body) {
        return new Effect(body, false);
    }

    /** 创建高优先级副作用（用于布局/关键状态同步）。 */
    public static Effect createHighPriority(Runnable body) {
        return new Effect(body, true);
    }

    /** 注册下一次重跑或销毁前的清理动作。 */
    public void setCleanup(Runnable cleanup) {
        this.pendingCleanup = cleanup;
    }

    private void execute() {
        if (disposed) {
            return;
        }
        runCleanup();
        ReactiveRuntime.track(this, () -> {
            effectBody.run();
            return null;
        });
    }

    private void runCleanup() {
        if (pendingCleanup != null) {
            Runnable c = pendingCleanup;
            pendingCleanup = null;
            try {
                c.run();
            } catch (RuntimeException ex) {
                log.error("Effect 清理回调执行异常", ex);
            }
        }
    }

    @Override
    public boolean isHighPriority() {
        return highPriority;
    }

    @Override
    public void onDependencyChanged() {
        if (!disposed) {
            execute();
        }
    }

    @Override
    public void unsubscribe() {
        if (!disposed) {
            disposed = true;
            runCleanup();
        }
    }

    public boolean isDisposed() {
        return disposed;
    }
}
