package cc.fascinated.fascinatedutils.client.branding;

import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;

@UtilityClass
public class ModBranding {
    /**
     * Title for the mod settings screen, including the loaded mod version from Fabric metadata.
     *
     * @param titleKey the translation key of the settings screen title
     * @param buildInfo the running mod build
     * @return the translatable title component for the shell title bar
     */
    public Component modSettingsScreenTitle(String titleKey, BuildInfo buildInfo) {
        return Component.translatable(titleKey, Component.text(buildInfo.modVersion()));
    }
}
