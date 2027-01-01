package cc.fascinated.fascinatedutils.systems.modules.impl.hurtcam;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;

@Getter
public class HurtcamModule extends Module {

    private final BooleanSetting cancelHurtcamAnimation = BooleanSetting.builder().id("cancel_hurtcam_animation").defaultValue(false).build();

    public HurtcamModule(Translator translator) {
        super(translator, ModuleId.HURTCAM, "Hurtcam", ModuleCategory.GENERAL);

        addSetting(cancelHurtcamAnimation);
    }
}
