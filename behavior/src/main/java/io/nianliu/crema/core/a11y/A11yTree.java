package io.nianliu.crema.core.a11y;

import io.nianliu.crema.core.Element;
import io.nianliu.crema.core.geom.Rect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * 窗口级无障碍语义树（支持按需重建、模态子树隔离、文本快照输出与节点查找）。
 *
 * @author nianliu-jj
 * @since 2026-12-07
 */
public final class A11yTree {

    private static final Logger log = LoggerFactory.getLogger(A11yTree.class);

    /** 语义树节点不可变快照。 */
    public record Node(
            long id,
            Element element,
            Semantics semantics,
            Rect bounds,
            List<Node> children
    ) {
        public Node {
            children = children != null ? List.copyOf(children) : List.of();
        }
    }

    private final Node root;
    private final long focusedNodeId;

    private A11yTree(Node root, long focusedNodeId) {
        this.root = root;
        this.focusedNodeId = focusedNodeId;
    }

    /** 从根元素构建语义树快照；若存在模态节点则优先聚焦模态子树。 */
    public static A11yTree build(Element rootElement) {
        if (rootElement == null) {
            return new A11yTree(null, -1L);
        }
        long[] focusedId = new long[]{-1L};
        Node rootNode = buildNode(rootElement, focusedId);
        if (log.isTraceEnabled()) {
            log.trace("构建 A11yTree 完成，focusedId={}", focusedId[0]);
        }
        return new A11yTree(rootNode, focusedId[0]);
    }

    private static Node buildNode(Element el, long[] focusedId) {
        Semantics sem = el.buildSemantics();
        if (sem.hasState(State.FOCUSED)) {
            focusedId[0] = el.uniqueId();
        }
        List<Node> childNodes = new ArrayList<>();
        for (Element child : el.children()) {
            if (!child.isVisible()) {
                continue;
            }
            Node cn = buildNode(child, focusedId);
            if (cn != null) {
                childNodes.add(cn);
            }
        }
        // 若存在模态弹层子节点，屏蔽非模态兄弟（对齐 kerneltile.a11y.tree 模态隔离）
        Node modalChild = null;
        for (int i = childNodes.size() - 1; i >= 0; i--) {
            if (childNodes.get(i).semantics().hasState(State.MODAL)) {
                modalChild = childNodes.get(i);
                break;
            }
        }
        if (modalChild != null) {
            childNodes = List.of(modalChild);
        }
        return new Node(el.uniqueId(), el, sem, el.bounds(), childNodes);
    }

    public Node root() { return root; }

    public long focusedNodeId() { return focusedNodeId; }

    /** 扁平遍历全部语义节点。 */
    public List<Node> flatten() {
        if (root == null) {
            return Collections.emptyList();
        }
        List<Node> out = new ArrayList<>();
        collect(root, out);
        return out;
    }

    private static void collect(Node node, List<Node> out) {
        out.add(node);
        for (Node c : node.children()) {
            collect(c, out);
        }
    }

    /** 按角色和名称查找节点（便于自动化无障碍验收）。 */
    public Optional<Node> findByRoleAndLabel(Role role, String label) {
        return flatten().stream()
                .filter(n -> n.semantics().role() == role && n.semantics().label().equals(label))
                .findFirst();
    }

    /** 按元素 ID 查找节点。 */
    public Optional<Node> findById(long id) {
        return flatten().stream().filter(n -> n.id() == id).findFirst();
    }

    /** 输出确定性可读语义树快照，用于回归对比与黄金快照测试。 */
    public String dumpSnapshot() {
        if (root == null) {
            return "<empty>";
        }
        StringBuilder sb = new StringBuilder();
        dumpNode(root, 0, sb);
        return sb.toString();
    }

    private static void dumpNode(Node node, int depth, StringBuilder sb) {
        sb.append("  ".repeat(depth));
        Semantics s = node.semantics();
        sb.append(s.role().name());
        if (!s.label().isEmpty()) {
            sb.append(" \"").append(s.label()).append("\"");
        }
        if (!s.value().isEmpty()) {
            sb.append(" value=\"").append(s.value()).append("\"");
        }
        if (!s.states().isEmpty()) {
            sb.append(" ").append(s.states());
        }
        if (!s.errorMessage().isEmpty()) {
            sb.append(" error=\"").append(s.errorMessage()).append("\"");
        }
        sb.append('\n');
        for (Node child : node.children()) {
            dumpNode(child, depth + 1, sb);
        }
    }
}
