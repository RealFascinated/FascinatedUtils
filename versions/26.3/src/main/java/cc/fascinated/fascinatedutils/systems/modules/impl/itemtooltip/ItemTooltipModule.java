package cc.fascinated.fascinatedutils.systems.modules.impl.itemtooltip;

import cc.fascinated.fascinatedutils.platform.gui.AdventureText;
import cc.fascinated.fascinatedutils.platform.gui.TextLine;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleCategory;
import cc.fascinated.fascinatedutils.common.util.ByteUtils;
import cc.fascinated.fascinatedutils.common.item.ItemStackSizeCalculator;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import lombok.Getter;
import net.minecraft.world.item.ItemStack;

import java.util.List;

@Getter
public class ItemTooltipModule extends Module {

    private final BooleanSetting gapAboveInfo = BooleanSetting.builder().id("gap_above_info").defaultValue(true).build();

    private final BooleanSetting showItemSize = BooleanSetting.builder().id("show_item_size").defaultValue(true).build();

    private long cachedByteSize;
    private int cachedLanguageGeneration;
    private boolean cachedGap;
    private List<TextLine> cachedLines = List.of();

    public ItemTooltipModule(Translator translator) {
        super(translator, ModuleId.ITEM_TOOLTIP, "Item Tooltip", ModuleCategory.GENERAL);
        addSetting(gapAboveInfo);
        addSetting(showItemSize);
    }

    /**
     * Builds the item size tooltip lines for a stack: an optional blank gap followed by the size label.
     *
     * @param stack the stack being described
     * @return the lines to append, empty when item size is disabled or the stack has no measurable size
     */
    public List<TextLine> itemSizeLines(ItemStack stack) {
        if (!showItemSize.isEnabled()) {
            return List.of();
        }
        long byteSize = ItemStackSizeCalculator.INSTANCE.getStackSize(stack);
        if (byteSize <= 0) {
            return List.of();
        }
        int languageGeneration = getTranslator().generation();
        boolean includeGap = gapAboveInfo.isEnabled();
        if (cachedByteSize != byteSize || cachedLanguageGeneration != languageGeneration || cachedGap != includeGap) {
            TextLine sizeLine = AdventureText.line(Component.text(
                    getTranslator().translate("alumite.module.itemtooltip.item_size", ByteUtils.formatBytes(byteSize, 2)),
                    TextColor.color(0xAAAAAA)));
            cachedLines = includeGap ? List.of(AdventureText.line(Component.empty()), sizeLine) : List.of(sizeLine);
            cachedByteSize = byteSize;
            cachedLanguageGeneration = languageGeneration;
            cachedGap = includeGap;
        }
        return cachedLines;
    }
}
