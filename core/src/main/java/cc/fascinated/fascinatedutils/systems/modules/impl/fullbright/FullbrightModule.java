package cc.fascinated.fascinatedutils.systems.modules.impl.fullbright;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;

@Getter
public class FullbrightModule extends Module {

    private final SliderSetting brightness = SliderSetting.builder().id("brightness").defaultValue(1f).minValue(0.1f).maxValue(1f).step(0.1f).build();

    public FullbrightModule(Translator translator) {
        super(translator, ModuleId.FULLBRIGHT, ModUiTextures.BULB, ModuleCategory.GENERAL);
        addSetting(brightness);
    }
}
