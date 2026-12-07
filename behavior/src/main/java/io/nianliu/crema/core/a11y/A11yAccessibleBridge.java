package io.nianliu.crema.core.a11y;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.accessibility.Accessible;
import javax.accessibility.AccessibleAction;
import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import javax.accessibility.AccessibleState;
import javax.accessibility.AccessibleStateSet;
import javax.accessibility.AccessibleValue;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Swing {@link AccessibleContext} 桥接层：将 {@link A11yTree} 映射为操作系统读屏器
 * （Windows Java Access Bridge / UIA、macOS NSAccessibility）可识别的无障碍树并支持细粒度变更播报。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class A11yAccessibleBridge {

    private static final Logger log = LoggerFactory.getLogger(A11yAccessibleBridge.class);

    private final List<String> announcements = new ArrayList<>();
    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private A11yTree currentTree;

    /** 刷新桥接树并对比焦点变化以发送无障碍变更事件。 */
    public void updateTree(A11yTree nextTree) {
        long oldFocus = currentTree != null ? currentTree.focusedNodeId() : -1L;
        long newFocus = nextTree != null ? nextTree.focusedNodeId() : -1L;
        this.currentTree = nextTree;
        if (oldFocus != newFocus) {
            if (log.isDebugEnabled()) {
                log.debug("无障碍焦点切换: {} -> {}", oldFocus, newFocus);
            }
            pcs.firePropertyChange(AccessibleContext.ACCESSIBLE_STATE_PROPERTY, oldFocus, newFocus);
        }
    }

    /** 触发屏幕阅读器动态播报（如 Toast、表单校验错误、InfoBar）。 */
    public void announce(String message, Semantics.LiveRegion region) {
        if (message == null || message.isBlank() || region == Semantics.LiveRegion.OFF) {
            return;
        }
        announcements.add(message);
        if (log.isDebugEnabled()) {
            log.debug("无障碍动态播报 [{}]: {}", region, message);
        }
        pcs.firePropertyChange(AccessibleContext.ACCESSIBLE_NAME_PROPERTY, null, message);
    }

    public List<String> announcements() {
        return List.copyOf(announcements);
    }

    public void clearAnnouncements() {
        announcements.clear();
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        pcs.addPropertyChangeListener(listener);
    }

    /** 将指定语义树节点包装为标准 {@link Accessible} 对象。 */
    public static Accessible wrap(A11yTree.Node node) {
        return () -> new NodeAccessibleContext(node);
    }

    /** 将 Crema 语义角色映射为 Swing {@link AccessibleRole}。 */
    public static AccessibleRole mapRole(Role role) {
        return switch (role) {
            case WINDOW -> AccessibleRole.FRAME;
            case BUTTON, TOGGLE_BUTTON -> AccessibleRole.PUSH_BUTTON;
            case CHECKBOX, SWITCH -> AccessibleRole.CHECK_BOX;
            case RADIO -> AccessibleRole.RADIO_BUTTON;
            case SLIDER -> AccessibleRole.SLIDER;
            case SPIN_BUTTON -> AccessibleRole.SPIN_BOX;
            case TEXT_FIELD, SEARCH_BOX -> AccessibleRole.TEXT;
            case PASSWORD_FIELD -> AccessibleRole.PASSWORD_TEXT;
            case COMBO_BOX -> AccessibleRole.COMBO_BOX;
            case LIST -> AccessibleRole.LIST;
            case LIST_ITEM -> AccessibleRole.LIST_ITEM;
            case TREE, TREE_ITEM -> AccessibleRole.TREE;
            case TABLE, GRID -> AccessibleRole.TABLE;
            case TAB_LIST -> AccessibleRole.PAGE_TAB_LIST;
            case TAB -> AccessibleRole.PAGE_TAB;
            case MENU_BAR -> AccessibleRole.MENU_BAR;
            case MENU -> AccessibleRole.MENU;
            case MENU_ITEM -> AccessibleRole.MENU_ITEM;
            case DIALOG, ALERT_DIALOG -> AccessibleRole.DIALOG;
            case ALERT, STATUS -> AccessibleRole.ALERT;
            case TOOLTIP -> AccessibleRole.TOOL_TIP;
            case PROGRESS_BAR -> AccessibleRole.PROGRESS_BAR;
            case LINK -> AccessibleRole.HYPERLINK;
            case HEADING, STATIC_TEXT -> AccessibleRole.LABEL;
            case IMAGE -> AccessibleRole.ICON;
            case SEPARATOR -> AccessibleRole.SEPARATOR;
            case SCROLL_BAR -> AccessibleRole.SCROLL_BAR;
            case TOOLBAR -> AccessibleRole.TOOL_BAR;
            default -> AccessibleRole.PANEL;
        };
    }

    private static final class NodeAccessibleContext extends AccessibleContext implements AccessibleAction, AccessibleValue {
        private final A11yTree.Node node;

        NodeAccessibleContext(A11yTree.Node node) {
            this.node = node;
        }

        @Override public String getAccessibleName() { return node.semantics().label(); }

        @Override public String getAccessibleDescription() {
            String err = node.semantics().errorMessage();
            String desc = node.semantics().description();
            return err.isEmpty() ? desc : (desc.isEmpty() ? err : desc + " " + err);
        }

        @Override public AccessibleRole getAccessibleRole() { return mapRole(node.semantics().role()); }

        @Override public AccessibleStateSet getAccessibleStateSet() {
            AccessibleStateSet set = new AccessibleStateSet();
            Semantics s = node.semantics();
            if (!s.hasState(State.DISABLED)) set.add(AccessibleState.ENABLED);
            if (!s.hasState(State.HIDDEN)) set.add(AccessibleState.VISIBLE);
            if (s.hasState(State.FOCUSABLE)) set.add(AccessibleState.FOCUSABLE);
            if (s.hasState(State.FOCUSED)) set.add(AccessibleState.FOCUSED);
            if (s.hasState(State.CHECKED)) set.add(AccessibleState.CHECKED);
            if (s.hasState(State.SELECTED)) set.add(AccessibleState.SELECTED);
            if (s.hasState(State.EXPANDED)) set.add(AccessibleState.EXPANDED);
            if (s.hasState(State.COLLAPSED)) set.add(AccessibleState.COLLAPSED);
            if (s.hasState(State.PRESSED)) set.add(AccessibleState.PRESSED);
            if (s.hasState(State.MODAL)) set.add(AccessibleState.MODAL);
            if (s.hasState(State.BUSY)) set.add(AccessibleState.BUSY);
            return set;
        }

        @Override public int getAccessibleIndexInParent() { return 0; }
        @Override public int getAccessibleChildrenCount() { return node.children().size(); }
        @Override public Accessible getAccessibleChild(int i) { return wrap(node.children().get(i)); }
        @Override public Locale getLocale() { return Locale.getDefault(); }
        @Override public AccessibleAction getAccessibleAction() { return this; }
        @Override public AccessibleValue getAccessibleValue() {
            return node.semantics().numericValue() != null ? this : null;
        }

        @Override public int getAccessibleActionCount() { return node.semantics().supportedActions().size(); }

        @Override public String getAccessibleActionDescription(int i) {
            List<Action> actions = new ArrayList<>(node.semantics().supportedActions());
            return (i >= 0 && i < actions.size()) ? actions.get(i).name() : null;
        }

        @Override public boolean doAccessibleAction(int i) {
            List<Action> actions = new ArrayList<>(node.semantics().supportedActions());
            if (i >= 0 && i < actions.size()) {
                return node.semantics().performAction(actions.get(i));
            }
            return false;
        }

        @Override public Number getCurrentAccessibleValue() { return node.semantics().numericValue(); }
        @Override public boolean setCurrentAccessibleValue(Number n) {
            return n != null && node.semantics().performAction(Action.SET_VALUE, n.doubleValue());
        }
        @Override public Number getMinimumAccessibleValue() { return node.semantics().minValue(); }
        @Override public Number getMaximumAccessibleValue() { return node.semantics().maxValue(); }
    }
}
