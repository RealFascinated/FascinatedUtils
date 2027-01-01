package cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.node.base.InteractiveNode;
import cc.fascinated.fascinatedutils.gui.node.display.media.TextureNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

/**
 * A setting label followed by a chevron, which unfolds or folds the setting's sub-settings when pressed. The hover fill
 * and focus ring reach past the label, so the label stays aligned with the labels of other rows.
 */
public class DisclosureNode extends InteractiveNode<DisclosureNode> {

    private static final int CHEVRON_SIZE = 16;
    private static final int LEFT_OVERHANG = 6;

    private final Runnable toggle;

    /**
     * Creates the node.
     *
     * @param label    the setting label
     * @param expanded whether the sub-settings are currently shown
     * @param toggle   flips the expanded state
     */
    public DisclosureNode(TextNode label, boolean expanded, Runnable toggle) {
        this.toggle = toggle;
        height(UiMetrics.COMPACT_CONTROL_HEIGHT).rowGap(0).alignY(0.5f);
        addChild(label);
        addChild(new TextureNode()
                .setTexture((expanded ? ModUiTextures.CHEVRON_DOWN : ModUiTextures.CHEVRON_RIGHT).texture())
                .setTintResolver(UiTheme::textMuted)
                .size(CHEVRON_SIZE)
                .alignY(0.5f));
    }

    @Override
    protected boolean activate() {
        toggle.run();
        return true;
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        int positionX = bounds().positionX() - LEFT_OVERHANG;
        int width = bounds().width() + LEFT_OVERHANG;
        if (isHovered()) {
            renderFrame.drawRoundedRect(positionX, bounds().positionY(), width, bounds().height(), UiMetrics.RADIUS,
                    isPressed() ? renderFrame.theme().pressedFill() : renderFrame.theme().surfaceRaised());
        }
        drawFocusRing(renderFrame, positionX, bounds().positionY(), width, bounds().height(), UiMetrics.RADIUS);
    }
}
