package cc.fascinated.fascinatedutils.systems.modules.impl.itemtooltip;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.common.util.ByteUtils;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.List;

@Getter
public class ItemTooltipModule extends Module {

    private final BooleanSetting gapAboveInfo = BooleanSetting.builder().id("gap_above_info").defaultValue(true).build();

    private final BooleanSetting showItemSize = BooleanSetting.builder().id("show_item_size").defaultValue(true).build();

    @Getter(AccessLevel.NONE)
    private final TextService textService;

    private long cachedByteSize;
    private int cachedLanguageGeneration;
    private boolean cachedGap;
    private List<TextLine> cachedLines = List.of();

    /**
     * @param translator the translator used for the size label
     * @param textService the service that lays out the size label
     */
    public ItemTooltipModule(Translator translator, TextService textService) {
        super(translator, ModuleId.ITEM_TOOLTIP, ModUiTextures.MESSAGE_2, ModuleCategory.GENERAL);
        this.textService = textService;
        addSetting(gapAboveInfo);
        addSetting(showItemSize);
    }

    /**
     * Builds the item size tooltip lines for a stack: an optional blank gap followed by the size label.
     * Callers skip the size calculation when item size is disabled, so this only guards against unmeasurable stacks.
     *
     * @param byteSize the stack's measured size in bytes
     * @return the lines to append, empty when the stack has no measurable size
     */
    public List<TextLine> itemSizeLines(long byteSize) {
        if (byteSize <= 0) {
            return List.of();
        }
        int languageGeneration = getTranslator().generation();
        boolean includeGap = gapAboveInfo.isEnabled();
        if (cachedByteSize != byteSize || cachedLanguageGeneration != languageGeneration || cachedGap != includeGap) {
            TextLine sizeLine = textService.component(Component.text(
                    getTranslator().translate("alumite.module.itemtooltip.item_size", ByteUtils.formatBytes(byteSize, 2)),
                    TextColor.color(0xAAAAAA)));
            cachedLines = includeGap ? List.of(textService.component(Component.empty()), sizeLine) : List.of(sizeLine);
            cachedByteSize = byteSize;
            cachedLanguageGeneration = languageGeneration;
            cachedGap = includeGap;
        }
        return cachedLines;
    }
}
