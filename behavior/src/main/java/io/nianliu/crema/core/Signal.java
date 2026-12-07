package io.nianliu.crema.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * 细粒度响应式状态容器（对标 Floem Signal / Vue Ref / Solid Signal）。
 * <p>
 * 读取 {@link #get()} 时自动向当前活跃的 {@link Derived} 或 {@link Effect} 注册依赖；
 * 写入新值（非等值）时通知所有依赖者与显式订阅者。
 *
 * @param <T> 状态值类型
 * @author nianliu-jj
 * @since 2026-12-07
 */
public class Signal<T> {

    private static final Logger log = LoggerFactory.getLogger(Signal.class);

    private volatile T value;
    private final Set<ReactiveRuntime.Observer> observers = new CopyOnWriteArraySet<>();
    private final List<Consumer<T>> listeners = new ArrayList<>();

    public Signal(T initialValue) {
        this.value = initialValue;
    }

    /** 静态工厂方法。 */
    public static <T> Signal<T> of(T initialValue) {
        return new Signal<>(initialValue);
    }

    /** 读取当前值，并在追踪上下文中自动建立依赖关系。 */
    public T get() {
        if (ReactiveRuntime.isTracking()) {
            ReactiveRuntime.Observer obs = ReactiveRuntime.currentObserver();
            if (obs != null) {
                observers.add(obs);
            }
        }
        return value;
    }

    /** 无追踪读取当前值，适用于热路径或日志读取。 */
    public T getUntracked() {
        return value;
    }

    /** 写入新值；若值相等则跳过通知。 */
    public void set(T newValue) {
        T oldValue = this.value;
        if (Objects.equals(oldValue, newValue)) {
            return;
        }
        this.value = newValue;
        if (log.isTraceEnabled()) {
            log.trace("Signal 值变更: {} -> {} (观测者={}, 监听器={})", oldValue, newValue, observers.size(), listeners.size());
        }
        notifyAllDependents(newValue);
    }

    /** 基于当前值原子变换并写入新值。 */
    public void update(UnaryOperator<T> updater) {
        Objects.requireNonNull(updater, "updater 不能为空");
        set(updater.apply(this.value));
    }

    /** 取消指定观测者的依赖。 */
    void removeObserver(ReactiveRuntime.Observer observer) {
        observers.remove(observer);
    }

    /** 订阅值变更事件，返回可释放的订阅句柄（自动绑定当前 ReactiveScope）。 */
    public Subscription subscribe(Consumer<T> listener) {
        Objects.requireNonNull(listener, "listener 不能为空");
        synchronized (listeners) {
            listeners.add(listener);
        }
        Subscription sub = () -> {
            synchronized (listeners) {
                listeners.remove(listener);
            }
        };
        ReactiveScope scope = ReactiveRuntime.currentScope();
        if (scope != null) {
            scope.track(sub);
        }
        return sub;
    }

    protected void notifyAllDependents(T newValue) {
        List<Consumer<T>> snapshot;
        synchronized (listeners) {
            snapshot = listeners.isEmpty() ? List.of() : new ArrayList<>(listeners);
        }
        for (Consumer<T> listener : snapshot) {
            try {
                listener.accept(newValue);
            } catch (RuntimeException ex) {
                log.error("Signal 监听器执行异常", ex);
            }
        }
        if (!observers.isEmpty()) {
            ReactiveRuntime.batch(() -> {
                for (ReactiveRuntime.Observer obs : observers) {
                    ReactiveRuntime.schedule(obs);
                }
            });
        }
    }
}
