package cc.fascinated.fascinatedutils.systems.worldsize;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.worldsize.WorldSizeModule;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.Style;
import net.minecraft.world.level.storage.LevelSummary;

/**
 * Adds the world's size to the info line of a world list entry. The entry mixins only hook the vanilla content build and
 * delegate here, so the line is written once for every game version.
 */
public class WorldListEntryHooks {
    private static final int SECONDARY_COLOR = -8355712;

    /**
     * Rewrites the entry's info line to append the world's size when the World Size module is enabled and knows the size.
     *
     * @param summary  the world's summary, which provides the base info line and the level id
     * @param infoText the info text widget of the entry, which receives the new message
     * @param list     the list the entry belongs to, which gives the right edge of the row
     * @param textX    the x position of the entry's text
     */
    public void prependSizeToInfoText(LevelSummary summary, StringWidget infoText, WorldSelectionList list, int textX) {
        WorldSizeModule module = ModuleRegistry.INSTANCE.getModule(WorldSizeModule.class).orElse(null);
        Component baseInfo = ComponentUtils.mergeStyles(summary.getInfo(), Style.EMPTY.withColor(SECONDARY_COLOR));
        Component message = baseInfo;
        if (module != null && module.isEnabled()) {
            String size = module.getFormattedSize(summary.getLevelId()).orElse(null);
            if (size != null) {
                message = Component.empty().append(baseInfo).append(Component.literal(" (" + size + ")").withStyle(Style.EMPTY.withColor(SECONDARY_COLOR)));
            }
        }
        infoText.setMessage(message);
        infoText.setMaxWidth(list.getRowRight() - textX - 2);
    }
}
