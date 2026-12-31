package cc.fascinated.fascinatedutils.gui.screens.impl.hudeditor;

import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;

/**
 * Full-screen node behind the HUD panels; pressing empty space clears the selection.
 */
public class HudEditorBackdropNode extends PositionedNode<HudEditorBackdropNode> {

    private final HudEditorPointerSession session;

    public HudEditorBackdropNode(HudEditorPointerSession session) {
        this.session = session;
        full();
    }

    @Override
    public boolean hitTarget() {
        return true;
    }

    @Override
    public boolean onPointerPress(UiEvent.PointerPress event) {
        if (event.button() != PointerButton.LEFT) {
            return false;
        }
        session.clearSelection();
        return true;
    }
}
