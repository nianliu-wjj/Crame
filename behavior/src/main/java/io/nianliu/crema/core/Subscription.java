package io.nianliu.crema.core;

import java.util.ArrayList;
import java.util.List;

/**
 * 响应式与事件订阅句柄，支持统一取消释放。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
@FunctionalInterface
public interface Subscription extends AutoCloseable {

    /** 空订阅（无副作用）。 */
    Subscription EMPTY = () -> {};

    /** 释放当前订阅。 */
    void unsubscribe();

    @Override
    default void close() {
        unsubscribe();
    }

    /** 将多个订阅聚合为单个复合订阅，统一释放。 */
    static Subscription composite(Subscription... subs) {
        List<Subscription> list = new ArrayList<>();
        if (subs != null) {
            for (Subscription s : subs) {
                if (s != null && s != EMPTY) {
                    list.add(s);
                }
            }
        }
        if (list.isEmpty()) {
            return EMPTY;
        }
        return () -> {
            for (Subscription s : list) {
                s.unsubscribe();
            }
            list.clear();
        };
    }
}
