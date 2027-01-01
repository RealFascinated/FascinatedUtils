package cc.fascinated.fascinatedutils.systems.modules.impl.titles;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;

@Getter
public class TitlesModule extends Module {
    private final SliderSetting scaleTitleAndSubtitle = SliderSetting.builder().id("scale_title_and_subtitle").defaultValue(1f).step(0.1f).minValue(0.1f).maxValue(1f).build();

    public TitlesModule(Translator translator) {
        super(translator, ModuleId.TITLES, ModUiTextures.TYPOGRAPHY, ModuleCategory.GENERAL);
        addSetting(scaleTitleAndSubtitle);
    }
}
