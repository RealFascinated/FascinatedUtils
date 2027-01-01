package cc.fascinated.fascinatedutils.systems.modules.impl.fogcustomizer;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;

@Getter
public class FogCustomizerModule extends Module {

    private static final String FOG_DENSITY_CATEGORY_KEY = "alumite.setting.category.fog_density";

    private final SliderSetting atmosphericFogStrength = SliderSetting.builder().id("atmospheric_fog").defaultValue(1f).minValue(0f).maxValue(2f).step(0.1f).categoryDisplayKey(FOG_DENSITY_CATEGORY_KEY).build();
    private final SliderSetting waterFogStrength = SliderSetting.builder().id("water_fog").defaultValue(1f).minValue(0f).maxValue(2f).step(0.1f).categoryDisplayKey(FOG_DENSITY_CATEGORY_KEY).build();
    private final SliderSetting netherFogStrength = SliderSetting.builder().id("nether_fog").defaultValue(1f).minValue(0f).maxValue(2f).step(0.1f).categoryDisplayKey(FOG_DENSITY_CATEGORY_KEY).build();
    private final SliderSetting endFogStrength = SliderSetting.builder().id("end_fog").defaultValue(1f).minValue(0f).maxValue(2f).step(0.1f).categoryDisplayKey(FOG_DENSITY_CATEGORY_KEY).build();

    public FogCustomizerModule(Translator translator) {
        super(translator, ModuleId.FOG_CUSTOMIZER, ModUiTextures.CLOUD, ModuleCategory.GENERAL);
        addSetting(atmosphericFogStrength);
        addSetting(waterFogStrength);
        addSetting(netherFogStrength);
        addSetting(endFogStrength);
    }
}
