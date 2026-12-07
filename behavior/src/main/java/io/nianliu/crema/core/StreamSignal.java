package io.nianliu.crema.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 异步与流式响应式原语集合：包含 {@link Resource}、{@link ChannelSignal}、{@link FutureSignal}
 * 及 {@link StreamSignal}（对标 Floem reactive.resource / async_channel / async_future / async_stream）。
 *
 * @param <T> 流/异步数据元素类型
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class StreamSignal<T> {

    private static final Logger log = LoggerFactory.getLogger(StreamSignal.class);

    private static final Executor VIRTUAL_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private final Signal<T> latest;
    private final Signal<Boolean> completed = Signal.of(false);
    private final Signal<Throwable> error = Signal.of(null);
    private final ConcurrentLinkedQueue<T> buffer = new ConcurrentLinkedQueue<>();

    public StreamSignal(T initial) {
        this.latest = Signal.of(initial);
    }

    /** 从生产者推送元素（线程安全，可从后台线程调用）。 */
    public void emit(T item) {
        if (completed.getUntracked()) {
            log.warn("尝试向已关闭的 StreamSignal 推送元素，已忽略");
            return;
        }
        buffer.offer(item);
        latest.set(item);
    }

    /** 标记流结束。 */
    public void complete() {
        completed.set(true);
    }

    /** 标记流异常。 */
    public void fail(Throwable cause) {
        log.error("StreamSignal 发生异常", cause);
        error.set(cause);
        completed.set(true);
    }

    public T get() {
        return latest.get();
    }

    public boolean isCompleted() {
        return completed.get();
    }

    public Throwable error() {
        return error.get();
    }

    /** 拉取并清空当前累积的缓冲项。 */
    public java.util.List<T> drain() {
        java.util.List<T> items = new java.util.ArrayList<>();
        T item;
        while ((item = buffer.poll()) != null) {
            items.add(item);
        }
        return items;
    }

    /**
     * 依赖驱动的异步资源加载器（含代次门控防旧响应覆盖新请求）。
     *
     * @param <K> 源键类型
     * @param <V> 加载结果类型
     */
    public static final class Resource<K, V> implements Subscription {

        public enum State { LOADING, READY, ERROR }

        private final Signal<State> state = Signal.of(State.LOADING);
        private final Signal<V> data = Signal.of(null);
        private final Signal<Throwable> error = Signal.of(null);
        private final AtomicLong generation = new AtomicLong();
        private final Effect watcher;

        public Resource(Supplier<K> sourceSupplier, Function<K, V> fetcher) {
            Objects.requireNonNull(sourceSupplier, "sourceSupplier 不能为空");
            Objects.requireNonNull(fetcher, "fetcher 不能为空");
            this.watcher = Effect.create(() -> {
                K key = sourceSupplier.get();
                long gen = generation.incrementAndGet();
                state.set(State.LOADING);
                error.set(null);
                if (log.isDebugEnabled()) {
                    log.debug("Resource 启动异步加载 gen={}, key={}", gen, key);
                }
                VIRTUAL_EXECUTOR.execute(() -> {
                    try {
                        V result = fetcher.apply(key);
                        if (generation.get() == gen) {
                            data.set(result);
                            state.set(State.READY);
                        }
                    } catch (Throwable ex) {
                        if (generation.get() == gen) {
                            log.error("Resource 加载异常 gen={}, key={}", gen, key, ex);
                            error.set(ex);
                            state.set(State.ERROR);
                        }
                    }
                });
            });
        }

        public State state() { return state.get(); }

        public V data() { return data.get(); }

        public Throwable error() { return error.get(); }

        public boolean isLoading() { return state() == State.LOADING; }

        @Override
        public void unsubscribe() {
            generation.incrementAndGet();
            watcher.unsubscribe();
        }
    }

    /**
     * 跨线程单向通道信号（后台线程 {@link #send(Object)}，UI 线程读取或消费）。
     */
    public static final class ChannelSignal<E> {
        private final ConcurrentLinkedQueue<E> queue = new ConcurrentLinkedQueue<>();
        private final Signal<E> latest = Signal.of(null);

        public void send(E value) {
            queue.offer(value);
            latest.set(value);
        }

        public E latest() {
            return latest.get();
        }

        public E poll() {
            return queue.poll();
        }

        public int pendingCount() {
            return queue.size();
        }
    }

    /**
     * CompletableFuture 到响应式信号的桥接器。
     */
    public static final class FutureSignal<V> {
        private final Signal<V> value = Signal.of(null);
        private final Signal<Boolean> done = Signal.of(false);
        private final Signal<Throwable> error = Signal.of(null);

        public FutureSignal(CompletableFuture<V> future) {
            Objects.requireNonNull(future, "future 不能为空");
            future.whenComplete((res, ex) -> {
                if (ex != null) {
                    error.set(ex);
                } else {
                    value.set(res);
                }
                done.set(true);
            });
        }

        public V get() { return value.get(); }

        public boolean isDone() { return done.get(); }

        public Throwable error() { return error.get(); }
    }
}
