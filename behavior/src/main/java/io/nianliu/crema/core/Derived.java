package io.nianliu.crema.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.Supplier;

/**
 * 惰性派生计算信号 / Memo（对标 Floem Memo / Vue Computed）。
 * <p>
 * 仅在被读取且处于脏状态时重算；若重算结果与旧值相等则不向下游传播失效。
 *
 * @param <T> 派生值类型
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class Derived<T> implements ReactiveRuntime.Observer {

    private static final Logger log = LoggerFactory.getLogger(Derived.class);

    private final Supplier<T> computer;
    private final Set<ReactiveRuntime.Observer> downstream = new CopyOnWriteArraySet<>();
    private T cachedValue;
    private boolean dirty = true;
    private boolean initialized = false;

    public Derived(Supplier<T> computer) {
        this.computer = Objects.requireNonNull(computer, "computer 不能为空");
    }

    public static <T> Derived<T> of(Supplier<T> computer) {
        return new Derived<>(computer);
    }

    /** 获取派生值（按需重算），并向当前外层观测者注册依赖。 */
    public T get() {
        if (ReactiveRuntime.isTracking()) {
            ReactiveRuntime.Observer obs = ReactiveRuntime.currentObserver();
            if (obs != null && obs != this) {
                downstream.add(obs);
            }
        }
        if (dirty || !initialized) {
            recompute();
        }
        return cachedValue;
    }

    /** 无追踪读取派生值。 */
    public T getUntracked() {
        if (dirty || !initialized) {
            recompute();
        }
        return cachedValue;
    }

    private void recompute() {
        T prev = cachedValue;
        T next = ReactiveRuntime.track(this, computer);
        cachedValue = next;
        dirty = false;
        initialized = true;
        if (log.isTraceEnabled()) {
            log.trace("Derived 重算完成: {} -> {}", prev, next);
        }
    }

    @Override
    public boolean isHighPriority() {
        // 派生节点优先于普通副作用刷新，保证下游读到一致快照
        return true;
    }

    @Override
    public void onDependencyChanged() {
        T prev = cachedValue;
        boolean wasInit = initialized;
        dirty = true;
        if (downstream.isEmpty()) {
            return;
        }
        recompute();
        if (!wasInit || !Objects.equals(prev, cachedValue)) {
            for (ReactiveRuntime.Observer obs : downstream) {
                ReactiveRuntime.schedule(obs);
            }
        }
    }
}
