package cc.fascinated.fascinatedutils.gui.screens.impl.hudeditor;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.systems.hud.layout.HudLayoutCanvas;
import cc.fascinated.fascinatedutils.systems.hud.node.HudPanelNode;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import lombok.Getter;

import java.util.function.Supplier;

/**
 * Editor node for one HUD panel: wraps the same {@link HudPanelNode} the game draws, lets the pointer drag it, and owns
 * the action buttons and scale handle as child nodes. The panel's own node is laid out first, so the wrapper, buttons
 * and handle follow whatever position and size the panel ended up with.
 */
public class HudEditorPanelNode extends UiNode {
    private static final int ACTION_ICON_SIZE = 10;

    /**
     * Panel edited by this node.
     */
    @Getter
    private final UiScale uiScale;
    private final HudPanel panel;
    private final HudEditorPointerSession session;
    private final Supplier<HudPanel> actionOwner;
    private final HudPanelNode panelNode;
    private final ButtonNode settingsButton;
    private final ButtonNode closeButton;
    private final HudScaleHandleNode scaleHandle;

    /**
     * Creates the node for one panel.
     *
     * @param translator the active translations for the UI
     * @param buildInfo the running mod build
     * @param panel           panel being edited
     * @param panelNode       the panel's node, composed for this frame exactly as the game composes it
     * @param session         shared editor state
     * @param openSettings   opens this panel’s settings
     * @param actionOwner     supplies the panel that currently shows the settings and close buttons
     * @param showScaleHandle whether the scale handle is shown
     */
    public HudEditorPanelNode(Translator translator, UiScale uiScale, HudPanel panel, HudPanelNode panelNode, HudEditorPointerSession session, Runnable openSettings, Supplier<HudPanel> actionOwner, boolean showScaleHandle) {
        this.uiScale = uiScale;
        this.panel = panel;
        this.panelNode = panelNode;
        this.session = session;
        this.actionOwner = actionOwner;
        settingsButton = new ButtonNode()
                .setIconCenter(ModUiTextures.SETTINGS.texture())
                .setIconSize(ACTION_ICON_SIZE)
                .setOnPress(openSettings)
                .setTooltip(() -> translator.translate("alumite.hud_editor.panel_settings"));
        settingsButton.size(HudEditorChrome.ACTION_BUTTON_SIZE);
        closeButton = new ButtonNode()
                .setIconCenter(ModUiTextures.CLOSE.texture())
                .setIconSize(ACTION_ICON_SIZE)
                .setVariant(ButtonNode.ButtonVariant.DANGER)
                .setOnPress(() -> session.disable(panel))
                .setTooltip(() -> translator.translate("alumite.hud_editor.panel_disable"));
        closeButton.size(HudEditorChrome.ACTION_BUTTON_SIZE);
        addChild(panelNode);
        addChild(settingsButton);
        addChild(closeButton);
        if (showScaleHandle) {
            scaleHandle = new HudScaleHandleNode(panel, session);
            addChild(scaleHandle);
        }
        else {
            scaleHandle = null;
        }
    }

    @Override
    public void layout(AlumiteGuiRenderer renderFrame, int positionX, int positionY, int width, int height) {
        int parentWidth = Math.round(HudLayoutCanvas.width(uiScale));
        int parentHeight = Math.round(HudLayoutCanvas.height(uiScale));
        panelNode.layout(renderFrame, 0, 0, parentWidth, parentHeight);
        bounds().set(panelNode.bounds().positionX(), panelNode.bounds().positionY(), panelNode.bounds().width(), panelNode.bounds().height());

        float panelX = panel.getHudState().getPositionX();
        float panelY = panel.getHudState().getPositionY();
        float scaledWidth = panel.getScaledWidth();
        boolean showActions = actionOwner.get() == panel;
        settingsButton.setVisible(showActions);
        closeButton.setVisible(showActions);
        if (showActions) {
            int barY = Math.round(HudEditorChrome.buttonBarY(panelY, panel.getScaledHeight())) + HudEditorChrome.ACTION_BUTTON_PAD;
            settingsButton.pos(Math.round(panelX) + HudEditorChrome.ACTION_BUTTON_PAD, barY);
            closeButton.pos(Math.round(panelX + scaledWidth) - HudEditorChrome.ACTION_BUTTON_SIZE - HudEditorChrome.ACTION_BUTTON_PAD, barY);
            settingsButton.layout(renderFrame, 0, 0, parentWidth, parentHeight);
            closeButton.layout(renderFrame, 0, 0, parentWidth, parentHeight);
        }
        if (scaleHandle != null) {
            scaleHandle.layout(renderFrame, 0, 0, parentWidth, parentHeight);
        }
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
        session.beginDrag(panel, event.pointerX(), event.pointerY());
        return true;
    }

    @Override
    public boolean onPointerMove(float pointerX, float pointerY) {
        if (session.dragging() != panel) {
            return false;
        }
        session.dragTo(pointerX, pointerY);
        return true;
    }

    @Override
    public boolean onPointerRelease(float pointerX, float pointerY, PointerButton button) {
        if (button != PointerButton.LEFT || session.dragging() != panel) {
            return false;
        }
        session.endInteraction();
        return true;
    }
}
