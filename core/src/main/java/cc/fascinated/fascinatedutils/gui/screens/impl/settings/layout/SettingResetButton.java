package cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;

/**
 * Icon button that resets one setting to its default. It is drawn and clickable only while the setting differs from
 * its default, so it is hidden by checking the setting each frame rather than by removing it from the row.
 */
public class SettingResetButton extends ButtonNode {

    private final Setting<?> setting;

    /**
     * Creates the button.
     *
     * @param setting the setting this button resets
     * @param onReset runs when the button is pressed while the setting is not at its default
     */
    public SettingResetButton(Setting<?> setting, Runnable onReset) {
        this.setting = setting;
        setIconCenter(ModUiTextures.REFRESH.texture());
        setVariant(ButtonVariant.GHOST);
        setOnPress(onReset);
    }

    @Override
    public boolean isDisabled() {
        return setting.isDefault() || super.isDisabled();
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        if (setting.isDefault()) {
            return;
        }
        super.renderSelf(renderFrame, deltaSeconds);
    }
}
