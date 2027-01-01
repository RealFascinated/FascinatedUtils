package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.platform.environment.Translator;

/**
 * Ghost button that shows one icon and explains itself with a translated tooltip.
 */
public class IconGhostButton extends ButtonNode {

    /**
     * Creates the button.
     *
     * @param translator translates the tooltip
     * @param icon the icon drawn in the button
     * @param tooltipKey the translation key of the tooltip text
     * @param onPress runs when the button is pressed
     */
    public IconGhostButton(Translator translator, ModUiTextures icon, String tooltipKey, Runnable onPress) {
        setIconCenter(icon.texture());
        setVariant(ButtonVariant.GHOST);
        setOnPress(onPress);
        setTooltip(() -> translator.translate(tooltipKey));
    }
}
