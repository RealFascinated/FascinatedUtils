package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;

/**
 * Ghost icon button that closes the surrounding screen.
 */
public class CloseButton extends ButtonNode {

    /**
     * Creates the button.
     *
     * @param onPress runs when the button is pressed
     */
    public CloseButton(Translator translator, Runnable onPress) {
        setIconCenter(ModUiTextures.CLOSE.texture());
        setVariant(ButtonVariant.GHOST);
        setOnPress(onPress);
        setTooltip(() -> translator.translate("alumite.common.close"));
    }
}
