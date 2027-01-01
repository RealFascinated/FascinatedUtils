package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;

@Getter
public class InventoryTweaksModule extends Module {

    private final BooleanSetting quickMove = BooleanSetting.builder().id("quick_move").defaultValue(true).build();
    private final BooleanSetting scrollMove = BooleanSetting.builder().id("scroll_move").defaultValue(true).build();
    private final BooleanSetting autoSwapNextTool = BooleanSetting.builder().id("auto_swap_next_tool").defaultValue(true).build();

    public InventoryTweaksModule(Translator translator) {
        super(translator, ModuleId.INVENTORY_TWEAKS, ModUiTextures.BACKPACK, ModuleCategory.GENERAL);

        addSetting(quickMove);
        addSetting(scrollMove);
        addSetting(autoSwapNextTool);
    }
}
