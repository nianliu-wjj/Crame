package io.nianliu.crema.core;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * 可写派生响应式信号（对标 Floem DerivedRwSignal）。
 * <p>
 * 通过独立的读转换与写回函数，将源信号双向投影为视图所需的数据类型。
 *
 * @param <T> 投影后的值类型
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class DerivedRwSignal<T> {

    private final Derived<T> reader;
    private final Consumer<T> writer;

    public DerivedRwSignal(Supplier<T> getter, Consumer<T> setter) {
        this.reader = Derived.of(Objects.requireNonNull(getter, "getter 不能为空"));
        this.writer = Objects.requireNonNull(setter, "setter 不能为空");
    }

    /** 从源 Signal 构造双向投影信号。 */
    public static <S, T> DerivedRwSignal<T> from(
            Signal<S> source,
            java.util.function.Function<S, T> readMapper,
            java.util.function.Function<T, S> writeMapper) {
        Objects.requireNonNull(source, "source 不能为空");
        return new DerivedRwSignal<>(
                () -> readMapper.apply(source.get()),
                val -> source.set(writeMapper.apply(val))
        );
    }

    public T get() {
        return reader.get();
    }

    public T getUntracked() {
        return reader.getUntracked();
    }

    public void set(T value) {
        writer.accept(value);
    }

    public void update(UnaryOperator<T> updater) {
        set(updater.apply(getUntracked()));
    }
}
