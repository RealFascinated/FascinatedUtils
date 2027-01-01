package cc.fascinated.fascinatedutils.systems.modules.impl.timechanger;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import lombok.Getter;

import java.time.LocalTime;

@Getter
public class TimeChangerModule extends Module {

    private final SliderSetting worldTime;

    public TimeChangerModule(Translator translator, Settings settings) {
        super(translator, ModuleId.TIME_CHANGER, ModUiTextures.CLOCK_EDIT, ModuleCategory.GENERAL);
        worldTime = SliderSetting.builder().id("world_time").defaultValue(8000f).minValue(0f).maxValue(23999f).step(500f).valueFormatter((value) -> {
            int ticks = value.intValue();
            // Minecraft day time 0 is 06:00, not midnight.
            int totalMinutes = ((int) ((ticks / 24000.0) * 24 * 60) + 6 * 60) % (24 * 60);
            return settings.getTimeFormat().getValue().format(LocalTime.of(totalMinutes / 60, totalMinutes % 60));
        }).build();
        addSetting(worldTime);
    }
}
