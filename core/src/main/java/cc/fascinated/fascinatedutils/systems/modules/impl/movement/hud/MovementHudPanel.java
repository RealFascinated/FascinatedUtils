package cc.fascinated.fascinatedutils.systems.modules.impl.movement.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.systems.hud.panel.MiniMessageHudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.movement.MovementModule;

import java.util.List;

public class MovementHudPanel extends MiniMessageHudPanel {

    public MovementHudPanel(MovementModule movementModule, TextService textService) {
        super(movementModule, textService, "movement", 0f);
    }

    @Override
    protected boolean hideWhenNoLines() {
        return true;
    }

    @Override
    protected List<String> computeMiniMessageLines(float deltaSeconds, boolean editorMode) {
        MovementModule movementHost = (MovementModule) hudHostModule();
        return movementHost.resolveMovementHudLines(editorMode);
    }
}
