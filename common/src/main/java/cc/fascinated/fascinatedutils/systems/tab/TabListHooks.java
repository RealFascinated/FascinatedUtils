package cc.fascinated.fascinatedutils.systems.tab;

import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.tab.TabModule;
import net.minecraft.network.chat.Component;

import java.util.Optional;

/**
 * The tab list behaviour: the player slot count, the ping column width and the ping labels. The tab overlay mixins only
 * hook the vanilla methods and delegate here, so the behaviour is written once for every game version.
 */
public class TabListHooks {
    private static final int MILLISECONDS_PING_EXTRA_COLUMN_PX = 45;

    /**
     * Returns the number of player slots the tab list shows, honouring the max player slots setting.
     *
     * @param vanillaCount the vanilla slot count
     * @return the configured slot count when the tab module is enabled and the setting is not at its default, otherwise the vanilla count
     */
    public long maxPlayerSlots(long vanillaCount) {
        Optional<TabModule> optionalTabModule = ModuleRegistry.INSTANCE.getModule(TabModule.class);
        if (optionalTabModule.isPresent()) {
            TabModule tabModule = optionalTabModule.get();
            if (!tabModule.isEnabled()) {
                return vanillaCount;
            }
            SliderSetting maxPlayerSlots = tabModule.getMaxPlayerSlots();
            return maxPlayerSlots.isDefault() ? vanillaCount : maxPlayerSlots.getValue().longValue();
        }
        return vanillaCount;
    }

    /**
     * Returns the width of the ping column, widened when the ping is shown in milliseconds.
     *
     * @param vanillaWidth the vanilla column width
     * @return the vanilla width, plus the extra milliseconds column when the tab module shows milliseconds
     */
    public int pingColumnWidth(int vanillaWidth) {
        Optional<TabModule> tabModuleOptional = ModuleRegistry.INSTANCE.getModule(TabModule.class);
        if (tabModuleOptional.isEmpty() || !tabModuleOptional.get().isEnabled() || tabModuleOptional.get().getPingMode().getValue() != TabModule.PingMode.MILLISECONDS) {
            return vanillaWidth;
        }
        return vanillaWidth + MILLISECONDS_PING_EXTRA_COLUMN_PX;
    }

    /**
     * Returns the tab module when it is present and enabled, which is the only state in which the ping icon is replaced.
     * Looked up once per ping icon so the caller can pass the module to the label and colour methods.
     *
     * @return the enabled tab module, or null when the module is absent or disabled
     */
    public TabModule enabledTabModule() {
        Optional<TabModule> tabModuleOptional = ModuleRegistry.INSTANCE.getModule(TabModule.class);
        if (tabModuleOptional.isEmpty() || !tabModuleOptional.get().isEnabled()) {
            return null;
        }
        return tabModuleOptional.get();
    }

    /**
     * Returns the label drawn for a latency when the ping is shown in milliseconds.
     *
     * @param tabModule the enabled tab module the label is built from
     * @param latency   the player's latency in milliseconds
     * @return the millisecond label for the latency
     */
    public Component millisecondsPingLabel(TabModule tabModule, int latency) {
        return ((MinecraftTextLine) tabModule.millisecondsPingLine(latency)).getContents();
    }

    /**
     * Returns the colour the millisecond label is drawn in for a latency.
     *
     * @param tabModule the enabled tab module the colour is chosen by
     * @param latency   the player's latency in milliseconds
     * @return the ARGB colour of the ping for this latency
     */
    public int pingColor(TabModule tabModule, int latency) {
        return tabModule.pingColor(latency);
    }
}
