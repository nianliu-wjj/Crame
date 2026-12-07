package io.nianliu.crema.core;

/**
 * 无值响应式触发器（对标 Floem Trigger），用于纯事件/版本号失效驱动。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class Trigger {

    private final Signal<Long> version = Signal.of(0L);

    /** 在当前响应式上下文中追踪本触发器。 */
    public void track() {
        version.get();
    }

    /** 触发一次版本递增并通知所有追踪者。 */
    public void notifyTrigger() {
        version.update(v -> v + 1L);
    }

    public long version() {
        return version.getUntracked();
    }
}
