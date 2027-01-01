package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;

/**
 * Ghost icon button that goes back to the previous screen or page.
 */
public class BackButton extends ButtonNode {

    /**
     * Creates the button.
     *
     * @param onPress runs when the button is pressed
     */
    public BackButton(Translator translator, Runnable onPress) {
        setIconCenter(ModUiTextures.ARROW_LEFT.texture());
        setVariant(ButtonVariant.GHOST);
        setOnPress(onPress);
        setTooltip(() -> translator.translate("alumite.common.back"));
    }
}
