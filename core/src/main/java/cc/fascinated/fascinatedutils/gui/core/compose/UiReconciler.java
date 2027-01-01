package cc.fascinated.fascinatedutils.gui.core.compose;

import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Matches the nodes of a freshly composed tree to the nodes of the previous tree so per-node state survives
 * recomposition. Nodes with a node id or key match by it anywhere in the tree; other nodes match by their parent's match,
 * class and index among same-class siblings that have neither.
 */
@Accessors(fluent = true)
public class UiReconciler {
    /**
     * Identity map from previous nodes to the nodes that replaced them, from the latest reconcile.
     */
    @Getter
    private final Map<UiNode, UiNode> previousToNext = new IdentityHashMap<>();
    /**
     * Focus-trapping nodes of the latest new tree, topmost candidate first.
     */
    @Getter
    private final List<UiNode> focusTraps = new ArrayList<>();
    private final Map<Object, UiNode> previousByIdentity = new HashMap<>();

    /**
     * Reconciles a new tree with the previous one: calls {@link UiNode#inheritState(UiNode)} on each matched node,
     * {@link UiNode#onComposed(UiComposeContext)} on every node and records the focus traps of the new tree.
     *
     * @param previousRoot the root of the previous tree, or null
     * @param nextRoot     the root of the new tree, or null
     * @param context      the context passed to {@link UiNode#onComposed(UiComposeContext)}
     */
    public void reconcile(UiNode previousRoot, UiNode nextRoot, UiComposeContext context) {
        // The collections are reused so recomposing every frame does not allocate them again.
        previousToNext.clear();
        focusTraps.clear();
        previousByIdentity.clear();
        if (nextRoot == null) {
            return;
        }
        collectIdentities(previousRoot, previousByIdentity);
        UiNode rootMatch = previousRoot != null && previousRoot.getClass() == nextRoot.getClass() ? previousRoot : null;
        visit(nextRoot, rootMatch, previousByIdentity, context);
        collectFocusTraps(nextRoot);
    }

    private void visit(UiNode next, UiNode previous, Map<Object, UiNode> previousByIdentity, UiComposeContext context) {
        if (previous != null) {
            previousToNext.put(previous, next);
            next.inheritState(previous);
        }
        next.onComposed(context);
        List<UiNode> nextChildren = next.childrenView();
        if (nextChildren.isEmpty()) {
            return;
        }
        Map<Class<?>, List<UiNode>> previousByClass = groupPositionalByClass(previous);
        Map<Class<?>, Integer> ordinals = new HashMap<>();
        for (UiNode nextChild : nextChildren) {
            UiNode match = null;
            Object identity = identityOf(nextChild);
            if (identity != null) {
                UiNode candidate = previousByIdentity.remove(identity);
                if (candidate != null && candidate.getClass() == nextChild.getClass()) {
                    match = candidate;
                }
            }
            else {
                int ordinal = ordinals.merge(nextChild.getClass(), 1, Integer::sum) - 1;
                List<UiNode> sameClass = previousByClass.get(nextChild.getClass());
                if (sameClass != null && ordinal < sameClass.size()) {
                    match = sameClass.get(ordinal);
                }
            }
            visit(nextChild, match, previousByIdentity, context);
        }
    }

    private static Map<Class<?>, List<UiNode>> groupPositionalByClass(UiNode previous) {
        if (previous == null || previous.childrenView().isEmpty()) {
            return Map.of();
        }
        Map<Class<?>, List<UiNode>> grouped = new HashMap<>();
        for (UiNode previousChild : previous.childrenView()) {
            if (identityOf(previousChild) == null) {
                grouped.computeIfAbsent(previousChild.getClass(), ignored -> new ArrayList<>()).add(previousChild);
            }
        }
        return grouped;
    }

    private static void collectIdentities(UiNode node, Map<Object, UiNode> output) {
        if (node == null) {
            return;
        }
        Object identity = identityOf(node);
        if (identity != null) {
            output.putIfAbsent(identity, node);
        }
        for (UiNode child : node.childrenView()) {
            collectIdentities(child, output);
        }
    }

    private void collectFocusTraps(UiNode node) {
        List<UiNode> childNodes = node.childrenView();
        for (int childIndex = childNodes.size() - 1; childIndex >= 0; childIndex--) {
            collectFocusTraps(childNodes.get(childIndex));
        }
        if (node.trapsFocus()) {
            focusTraps.add(node);
        }
    }

    private static Object identityOf(UiNode node) {
        String nodeId = node.nodeId();
        return nodeId != null && !nodeId.isBlank() ? nodeId : node.key();
    }
}
