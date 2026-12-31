package cc.fascinated.fascinatedutils.client;

import lombok.experimental.UtilityClass;
import net.minecraft.network.chat.Component;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;

@UtilityClass
public class ModBranding {
    /**
     * Title for the mod settings screen, including the loaded mod version from Fabric metadata.
     *
     * @param buildInfo the running mod build
     * @return the translatable title component for the shell title bar
     */
    public Component modSettingsScreenTitle(BuildInfo buildInfo) {
        return Component.translatable("alumite.setting.shell.title", buildInfo.modVersion());
    }
}
