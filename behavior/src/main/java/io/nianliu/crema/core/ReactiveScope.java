package io.nianliu.crema.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 响应式生命周期作用域树（对标 Floem Scope / Vue EffectScope）。
 * <p>
 * 在同一作用域中创建的 {@link Effect}、订阅及子作用域会在调用 {@link #dispose()} 时按逆序统一清理，
 * 避免长生命周期应用出现订阅泄漏。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class ReactiveScope implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(ReactiveScope.class);

    private final ReactiveScope parent;
    private final List<ReactiveScope> children = new ArrayList<>();
    private final List<Runnable> cleanups = new ArrayList<>();
    private boolean disposed;

    public ReactiveScope() {
        this(ReactiveRuntime.currentScope());
    }

    public ReactiveScope(ReactiveScope parent) {
        this.parent = parent;
        if (parent != null && !parent.disposed) {
            parent.children.add(this);
        }
    }

    /** 在当前作用域内执行代码块。 */
    public <T> T run(Supplier<T> body) {
        if (disposed) {
            log.warn("尝试在已释放的 ReactiveScope 上运行代码块，已忽略作用域绑定");
            return body.get();
        }
        return ReactiveRuntime.withScope(this, body);
    }

    /** 在当前作用域内执行无返回值代码块。 */
    public void run(Runnable body) {
        run(() -> {
            body.run();
            return null;
        });
    }

    /** 注册作用域销毁时的清理动作。 */
    public void onCleanup(Runnable cleanup) {
        if (cleanup == null) {
            return;
        }
        if (disposed) {
            cleanup.run();
            return;
        }
        cleanups.add(cleanup);
    }

    /** 绑定一个 Subscription 到本作用域。 */
    public void track(Subscription subscription) {
        if (subscription != null && subscription != Subscription.EMPTY) {
            onCleanup(subscription::unsubscribe);
        }
    }

    /** 创建子作用域。 */
    public ReactiveScope createChild() {
        return new ReactiveScope(this);
    }

    public boolean isDisposed() {
        return disposed;
    }

    /** 递归释放所有子作用域并按后进先出顺序执行清理回调。 */
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        if (log.isDebugEnabled()) {
            log.debug("释放 ReactiveScope，子作用域数={}，清理回调数={}", children.size(), cleanups.size());
        }
        List<ReactiveScope> childCopy = new ArrayList<>(children);
        children.clear();
        for (int i = childCopy.size() - 1; i >= 0; i--) {
            childCopy.get(i).dispose();
        }
        List<Runnable> cleanupCopy = new ArrayList<>(cleanups);
        cleanups.clear();
        for (int i = cleanupCopy.size() - 1; i >= 0; i--) {
            try {
                cleanupCopy.get(i).run();
            } catch (RuntimeException ex) {
                log.error("ReactiveScope 清理回调执行异常", ex);
            }
        }
        if (parent != null && !parent.disposed) {
            parent.children.remove(this);
        }
    }

    @Override
    public void close() {
        dispose();
    }
}
