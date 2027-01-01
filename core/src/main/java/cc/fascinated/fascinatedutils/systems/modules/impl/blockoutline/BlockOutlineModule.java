package cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;

@Getter
public class BlockOutlineModule extends Module {
    private final ColorSetting outlineColor = ColorSetting.builder().id("outline_color").defaultValue(new SettingColor(255, 255, 255, 255)).build();

    private final BooleanSetting showOutline = BooleanSetting.builder().id("show_outline").defaultValue(true).build();

    private final ColorSetting blockColor = ColorSetting.builder().id("block_color").defaultValue(new SettingColor(255, 255, 255, 80)).build();

    private final BooleanSetting showBlockColor = BooleanSetting.builder().id("show_block_color").defaultValue(false).build();

    public BlockOutlineModule(Translator translator) {
        super(translator, ModuleId.BLOCK_OUTLINE, ModUiTextures.CUBE, ModuleCategory.GENERAL);
        showOutline.addSubSetting(outlineColor);
        showBlockColor.addSubSetting(blockColor);
        addSetting(showOutline);
        addSetting(showBlockColor);
        addSetting(outlineColor);
        addSetting(blockColor);
    }
}
