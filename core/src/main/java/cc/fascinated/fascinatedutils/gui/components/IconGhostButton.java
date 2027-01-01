package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;

/**
 * Ghost button that shows one icon.
 */
public class IconGhostButton extends ButtonNode {

    /**
     * Creates the button.
     *
     * @param icon the icon drawn in the button
     * @param onPress runs when the button is pressed
     */
    public IconGhostButton(ModUiTextures icon, Runnable onPress) {
        setIconCenter(icon.texture());
        setVariant(ButtonVariant.GHOST);
        setOnPress(onPress);
    }
}
