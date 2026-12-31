package cc.fascinated.fascinatedutils.systems.titles;

import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.titles.TitlesModule;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.Optional;

/**
 * Scales the title and subtitle poses by the titles module setting. The title mixins only hook the vanilla scale calls
 * and delegate here, so the scaling is written once for every game version.
 */
public class TitleScaleHooks {
    /**
     * Multiplies the uniform scale of a title pose by the titles module setting. The pose is left untouched when the
     * module is disabled or the setting is at its default.
     *
     * @param args the arguments of the title's {@code scale} call; both axes are rewritten with the scaled value
     */
    public void scaleTitlePose(Args args) {
        Optional<TitlesModule> titlesOptional = ModuleRegistry.INSTANCE.getModule(TitlesModule.class);
        if (titlesOptional.isEmpty() || !titlesOptional.get().isEnabled()) {
            return;
        }
        TitlesModule module = titlesOptional.get();
        SliderSetting scaleTitleAndSubtitle = module.getScaleTitleAndSubtitle();
        if (!scaleTitleAndSubtitle.isDefault()) {
            float value = ((float) args.get(0)) * scaleTitleAndSubtitle.getValue().floatValue();
            args.set(0, value);
            args.set(1, value);
        }
    }
}
