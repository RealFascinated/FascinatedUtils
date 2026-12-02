package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.client.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import net.minecraft.client.resources.language.I18n;

/**
 * Ghost icon button that goes back to the previous screen or page.
 */
public class BackButton extends ButtonNode {

    /**
     * Creates the button.
     *
     * @param onPress runs when the button is pressed
     */
    public BackButton(Runnable onPress) {
        setIconCenter(ModUiTextures.BACK.getId());
        setVariant(ButtonVariant.GHOST);
        setOnPress(onPress);
        setTooltip(() -> I18n.get("alumite.common.back"));
    }
}
