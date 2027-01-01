package cc.fascinated.fascinatedutils.gui.core.compose;

import cc.fascinated.fascinatedutils.gui.core.UiTooltips;
import cc.fascinated.fascinatedutils.gui.core.state.UiStateStore;

import cc.fascinated.fascinatedutils.gui.core.input.UiInputRouter;

import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;

import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

public class UiHost {
    private static final long RECOMPOSE_INTERVAL_NANOS = 1_000_000_000L;

    private final UiTooltips tooltips = new UiTooltips();
    private final UiInputRouter inputRouter = new UiInputRouter(tooltips);
    @Getter
    @Accessors(fluent = true)
    private final UiStateStore stateStore = new UiStateStore(this::markDirty);
    private final UiComposeContext composeContext = new UiComposeContext();
    private final UiReconciler reconciler = new UiReconciler();

    @Getter
    @Accessors(fluent = true)
    private UiNode root;
    private boolean dirty = true;
    private boolean composing;
    private boolean recomposedSinceLayout;
    private long lastComposeNanos;
    @Setter
    private UiComposer composer;
    /**
     * Whether every layout pass calls the composer, for content that changes every frame. Reconciliation still carries
     * node state over, and the host's collections are reused, so this stays cheap for small trees. A composer whose
     * content did not change returns the root it returned last time, which skips reconciliation, mounting and the
     * layout of unchanged nodes.
     */
    @Setter
    private boolean recomposeEveryFrame;

    public void layout(int positionX, int positionY, int width, int height, AlumiteGuiRenderer renderFrame) {
        recompose();
        if (root == null) {
            return;
        }
        // Clean subtrees are skipped by layout itself; this only flags nodes whose content changed since last frame.
        root.validateLayout(renderFrame);
        root.layout(renderFrame, positionX, positionY, width, height);
        if (recomposedSinceLayout) {
            recomposedSinceLayout = false;
            // New nodes under the pointer must hover now, not after the next pointer move.
            inputRouter.refreshHover(root);
        }
    }

    public void render(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        if (root == null) {
            return;
        }
        root.render(renderFrame, deltaSeconds);
        tooltips.render(renderFrame, root.bounds().positionX() + root.bounds().width(), root.bounds().positionY() + root.bounds().height());
    }

    public boolean dispatch(UiEvent event) {
        if (root == null) {
            return false;
        }
        // A held pointer (e.g. dragging a scrollbar) mutates state that only a recompose picks up.
        if (!(event instanceof UiEvent.PointerMove) || inputRouter.hasPressed()) {
            dirty = true;
        }
        return inputRouter.dispatch(root, event);
    }

    /**
     * Whether a pointer hit target of the live tree lies under a point, honouring any active focus trap.
     *
     * @param pointerX the pointer X in the host's canvas
     * @param pointerY the pointer Y in the host's canvas
     * @return true when the point is over a node that takes pointer input
     */
    public boolean isOverHitTarget(float pointerX, float pointerY) {
        return root != null && inputRouter.isOverHitTarget(root, pointerX, pointerY);
    }

    /**
     * Unmounts the composed tree and clears input and tooltip state, keeping the state store and compose context so
     * the host can compose again with its state intact when its screen is shown later.
     */
    public void suspend() {
        inputRouter.reset();
        tooltips.reset();
        if (root != null) {
            root.unmountSubtree();
            root = null;
        }
        composer = null;
    }

    /**
     * Unmounts the composed tree and discards all of its state.
     */
    public void dispose() {
        suspend();
        stateStore.clear();
        composeContext.clear();
    }

    private void markDirty() {
        // State written while composing is already reflected in the tree being built.
        if (!composing) {
            dirty = true;
        }
    }

    private void recompose() {
        if (composer == null) {
            return;
        }
        long now = System.nanoTime();
        if (root != null && !recomposeEveryFrame && !dirty && now - lastComposeNanos < RECOMPOSE_INTERVAL_NANOS) {
            return;
        }
        dirty = false;
        lastComposeNanos = now;

        UiNode next;
        composing = true;
        try {
            next = composer.compose(stateStore);
        } finally {
            composing = false;
        }
        UiNode previousRoot = this.root;
        if (next == previousRoot) {
            return;
        }
        reconciler.reconcile(previousRoot, next, composeContext);
        inputRouter.retarget(reconciler.previousToNext(), reconciler.focusTraps());
        tooltips.retarget(reconciler.previousToNext());
        if (previousRoot != null) {
            previousRoot.unmountSubtree();
        }
        this.root = next;
        if (next != null) {
            next.mountSubtree();
        }
        recomposedSinceLayout = true;
        applyFocusRequest();
    }

    private void applyFocusRequest() {
        stateStore.applyFocusRequest(requestedFocusId -> {
            UiNode requestedNode = findById(root, requestedFocusId);
            if (requestedNode == null) {
                return false;
            }
            inputRouter.focusManager().focus(requestedNode);
            return true;
        });
    }

    private UiNode findById(UiNode node, String nodeId) {
        if (node == null) {
            return null;
        }
        if (nodeId.equals(node.nodeId())) {
            return node;
        }
        for (UiNode child : node.childrenView()) {
            UiNode found = findById(child, nodeId);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
