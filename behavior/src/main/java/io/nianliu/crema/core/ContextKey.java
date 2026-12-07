package io.nianliu.crema.core;

import java.util.Objects;

/**
 * 类型化上下文键，用于沿 {@link Element} 祖先链进行 Provider 注入与查找。
 *
 * @param <T> 上下文值类型
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class ContextKey<T> {

    private final String name;
    private final T defaultValue;

    private ContextKey(String name, T defaultValue) {
        this.name = Objects.requireNonNull(name, "name 不能为空");
        this.defaultValue = defaultValue;
    }

    public static <T> ContextKey<T> of(String name) {
        return new ContextKey<>(name, null);
    }

    public static <T> ContextKey<T> of(String name, T defaultValue) {
        return new ContextKey<>(name, defaultValue);
    }

    public String name() {
        return name;
    }

    public T defaultValue() {
        return defaultValue;
    }

    @Override
    public String toString() {
        return "ContextKey(" + name + ")";
    }
}
