package io.nianliu.crema.core.a11y;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 控件无障碍语义描述（包含角色、名称、描述、当前值、错误信息、状态集合、动态播报策略及可执行动作处理器）。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class Semantics {

    /** 动态区域播报级别（对齐 aria-live）。 */
    public enum LiveRegion { OFF, POLITE, ASSERTIVE }

    private Role role = Role.GENERIC;
    private String label = "";
    private String description = "";
    private String value = "";
    private String errorMessage = "";
    private String shortcut = "";
    private Double numericValue;
    private Double minValue;
    private Double maxValue;
    private int headingLevel = 0;
    private LiveRegion liveRegion = LiveRegion.OFF;
    private final EnumSet<State> states = EnumSet.noneOf(State.class);
    private final Map<Action, Consumer<Object>> actionHandlers = new EnumMap<>(Action.class);

    public static Semantics of(Role role, String label) {
        return new Semantics().role(role).label(label);
    }

    public Semantics role(Role role) {
        if (role != null) this.role = role;
        return this;
    }

    public Semantics label(String label) {
        this.label = label != null ? label : "";
        return this;
    }

    public Semantics description(String description) {
        this.description = description != null ? description : "";
        return this;
    }

    public Semantics value(String value) {
        this.value = value != null ? value : "";
        return this;
    }

    public Semantics errorMessage(String errorMessage) {
        this.errorMessage = errorMessage != null ? errorMessage : "";
        if (!this.errorMessage.isEmpty()) {
            states.add(State.INVALID);
        }
        return this;
    }

    public Semantics shortcut(String shortcut) {
        this.shortcut = shortcut != null ? shortcut : "";
        return this;
    }

    public Semantics range(double value, double min, double max) {
        this.numericValue = value;
        this.minValue = min;
        this.maxValue = max;
        return this;
    }

    public Semantics headingLevel(int level) {
        this.headingLevel = Math.max(0, Math.min(6, level));
        return this;
    }

    public Semantics liveRegion(LiveRegion region) {
        this.liveRegion = region != null ? region : LiveRegion.OFF;
        return this;
    }

    public Semantics state(State state, boolean active) {
        if (state != null) {
            if (active) states.add(state);
            else states.remove(state);
        }
        return this;
    }

    public Semantics addState(State state) {
        return state(state, true);
    }

    public Semantics onAction(Action action, Runnable handler) {
        if (action != null && handler != null) {
            actionHandlers.put(action, ignored -> handler.run());
        }
        return this;
    }

    public Semantics onActionWithArg(Action action, Consumer<Object> handler) {
        if (action != null && handler != null) {
            actionHandlers.put(action, handler);
        }
        return this;
    }

    /** 执行指定语义动作，返回是否已注册并处理。 */
    public boolean performAction(Action action, Object arg) {
        Consumer<Object> handler = actionHandlers.get(action);
        if (handler == null) {
            return false;
        }
        handler.accept(arg);
        return true;
    }

    public boolean performAction(Action action) {
        return performAction(action, null);
    }

    public Role role() { return role; }
    public String label() { return label; }
    public String description() { return description; }
    public String value() { return value; }
    public String errorMessage() { return errorMessage; }
    public String shortcut() { return shortcut; }
    public Double numericValue() { return numericValue; }
    public Double minValue() { return minValue; }
    public Double maxValue() { return maxValue; }
    public int headingLevel() { return headingLevel; }
    public LiveRegion liveRegion() { return liveRegion; }
    public Set<State> states() { return Collections.unmodifiableSet(states); }
    public boolean hasState(State state) { return states.contains(state); }
    public Set<Action> supportedActions() { return Collections.unmodifiableSet(actionHandlers.keySet()); }
}
