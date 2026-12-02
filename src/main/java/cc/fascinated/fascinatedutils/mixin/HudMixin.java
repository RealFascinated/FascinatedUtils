package cc.fascinated.fascinatedutils.mixin;

import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.scoreboard.ScoreboardModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.StatusEffectsModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.titles.TitlesModule;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.Optional;

/**
 * Hides the vanilla scoreboard sidebar and status effects, and scales the title and subtitle, when their modules are on.
 */
@Mixin(Hud.class)
public class HudMixin {
    @Unique
    private static final PerfProbe.Section ALUMITE$SIDEBAR = PerfProbe.INSTANCE.section("scoreboard.sidebar");
    @Unique
    private static final PerfProbe.Section ALUMITE$STATUS_EFFECTS = PerfProbe.INSTANCE.section("statuseffects.render");
    @Unique
    private static final PerfProbe.Section ALUMITE$TITLE = PerfProbe.INSTANCE.section("title.render");

    @Inject(method = "displayScoreboardSidebar", at = @At(value = "HEAD"), cancellable = true)
    private void alumite$displayScoreboardSidebar(GuiGraphicsExtractor graphics, Objective objective, CallbackInfo callbackInfo) {
        long start = ALUMITE$SIDEBAR.begin();
        try {
            if (ModuleRegistry.INSTANCE.isEnabled(ScoreboardModule.class)) {
                callbackInfo.cancel();
            }
        } finally {
            ALUMITE$SIDEBAR.end(start);
        }
    }

    @Inject(method = "extractEffects", at = @At(value = "HEAD"), cancellable = true)
    private void alumite$hideStatusEffects(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        long start = ALUMITE$STATUS_EFFECTS.begin();
        try {
            if (ModuleRegistry.INSTANCE.isEnabled(StatusEffectsModule.class)) {
                callbackInfo.cancel();
            }
        } finally {
            ALUMITE$STATUS_EFFECTS.end(start);
        }
    }

    @ModifyArgs(method = "extractTitle", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;", ordinal = 0))
    private void alumite$scaleTitle(Args args) {
        long start = ALUMITE$TITLE.begin();
        try {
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
        } finally {
            ALUMITE$TITLE.end(start);
        }
    }

    @ModifyArgs(method = "extractTitle", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;", ordinal = 1))
    private void alumite$scaleSubtitle(Args args) {
        long start = ALUMITE$TITLE.begin();
        try {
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
        } finally {
            ALUMITE$TITLE.end(start);
        }
    }
}
