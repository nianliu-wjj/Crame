package io.nianliu.crema.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 细粒度响应式运行时内核（对标 Floem / Solid / Vue 响应式系统）。
 * <p>
 * 负责线程本地依赖追踪栈、{@code batch} 原子批处理、{@code untrack} 无追踪读取、
 * 高/普通两级 Effect 优先级调度以及防无限循环保护。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class ReactiveRuntime {

    private static final Logger log = LoggerFactory.getLogger(ReactiveRuntime.class);

    /** 单次 flush 最大迭代轮数，防止循环依赖导致死循环。 */
    private static final int MAX_FLUSH_PASSES = 100;

    /** 响应式依赖节点抽象（Derived 或 Effect 均可作为观测者）。 */
    public interface Observer {
        void onDependencyChanged();

        default boolean isHighPriority() {
            return false;
        }
    }

    private static final class ThreadState {
        final Deque<Observer> trackingStack = new ArrayDeque<>();
        final Deque<ReactiveScope> scopeStack = new ArrayDeque<>();
        final Set<Observer> highQueue = new LinkedHashSet<>();
        final Set<Observer> normalQueue = new LinkedHashSet<>();
        int batchDepth = 0;
        boolean flushing = false;
    }

    private static final ThreadLocal<ThreadState> STATE = ThreadLocal.withInitial(ThreadState::new);

    private ReactiveRuntime() {}

    /** 获取当前正在追踪依赖的观测者（无追踪上下文时返回 null）。 */
    public static Observer currentObserver() {
        return STATE.get().trackingStack.peek();
    }

    /** 获取当前活跃的响应式作用域。 */
    public static ReactiveScope currentScope() {
        return STATE.get().scopeStack.peek();
    }

    /** 在指定观测者上下文中执行计算，自动收集所有被读取的 Signal/Derived 依赖。 */
    public static <T> T track(Observer observer, Supplier<T> computation) {
        ThreadState st = STATE.get();
        st.trackingStack.push(observer);
        try {
            return computation.get();
        } finally {
            st.trackingStack.pop();
        }
    }

    /** 在无依赖追踪上下文中执行读取，避免热路径产生多余订阅。 */
    public static <T> T untrack(Supplier<T> supplier) {
        ThreadState st = STATE.get();
        // 使用哨兵占位来暂时屏蔽外层 observer
        st.trackingStack.push(UntrackSentinel.INSTANCE);
        try {
            return supplier.get();
        } finally {
            st.trackingStack.pop();
        }
    }

    /** 判断当前是否处于被 untrack 屏蔽状态。 */
    public static boolean isTracking() {
        Observer obs = STATE.get().trackingStack.peek();
        return obs != null && obs != UntrackSentinel.INSTANCE;
    }

    /** 将作用域压栈执行。 */
    static <T> T withScope(ReactiveScope scope, Supplier<T> body) {
        ThreadState st = STATE.get();
        st.scopeStack.push(scope);
        try {
            return body.get();
        } finally {
            st.scopeStack.pop();
        }
    }

    /**
     * 原子批处理：批内所有 Signal 修改合并为批结束时的一次统一调度刷新。
     */
    public static void batch(Runnable action) {
        ThreadState st = STATE.get();
        st.batchDepth++;
        if (log.isTraceEnabled()) {
            log.trace("进入响应式 batch，当前嵌套深度={}", st.batchDepth);
        }
        try {
            action.run();
        } finally {
            st.batchDepth--;
            if (st.batchDepth == 0) {
                flush();
            }
        }
    }

    /** 调度观测者失效通知（按高/普通优先级分队）。 */
    public static void schedule(Observer observer) {
        if (observer == null || observer == UntrackSentinel.INSTANCE) {
            return;
        }
        ThreadState st = STATE.get();
        if (observer.isHighPriority()) {
            st.highQueue.add(observer);
        } else {
            st.normalQueue.add(observer);
        }
        if (st.batchDepth == 0 && !st.flushing) {
            flush();
        }
    }

    /** 排空高优先级与普通优先级队列，执行变更传播。 */
    public static void flush() {
        ThreadState st = STATE.get();
        if (st.flushing) {
            return;
        }
        st.flushing = true;
        int passes = 0;
        try {
            while (!st.highQueue.isEmpty() || !st.normalQueue.isEmpty()) {
                if (++passes > MAX_FLUSH_PASSES) {
                    log.error("响应式更新超过最大轮数上限 ({})，已强制中止以防死循环", MAX_FLUSH_PASSES);
                    st.highQueue.clear();
                    st.normalQueue.clear();
                    break;
                }
                Observer next;
                if (!st.highQueue.isEmpty()) {
                    var it = st.highQueue.iterator();
                    next = it.next();
                    it.remove();
                } else {
                    var it = st.normalQueue.iterator();
                    next = it.next();
                    it.remove();
                }
                try {
                    next.onDependencyChanged();
                } catch (RuntimeException ex) {
                    log.error("响应式观测者回调执行异常", ex);
                }
            }
        } finally {
            st.flushing = false;
        }
    }

    private enum UntrackSentinel implements Observer {
        INSTANCE;

        @Override
        public void onDependencyChanged() {}
    }
}
