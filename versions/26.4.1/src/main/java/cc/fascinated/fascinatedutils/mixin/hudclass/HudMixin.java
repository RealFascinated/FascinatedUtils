package cc.fascinated.fascinatedutils.mixin.hudclass;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.titles.TitleScaleHooks;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Scales the title and subtitle when the titles module asks for it. The sidebar and status effect hides are Fabric HUD elements.
 */
@Mixin(Hud.class)
public class HudMixin {
    @Unique
    private static final PerfProbe.Section ALUMITE$TITLE = PerfProbe.INSTANCE.section("title.render");

    @Unique
    private static final TitleScaleHooks ALUMITE$TITLE_SCALE = new TitleScaleHooks();

    @ModifyArgs(method = "extractTitle", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;", ordinal = 0))
    private void alumite$scaleTitle(Args args) {
        long start = ALUMITE$TITLE.begin();
        try {
            ALUMITE$TITLE_SCALE.scaleTitlePose(args);
        } finally {
            ALUMITE$TITLE.end(start);
        }
    }

    @ModifyArgs(method = "extractTitle", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;", ordinal = 1))
    private void alumite$scaleSubtitle(Args args) {
        long start = ALUMITE$TITLE.begin();
        try {
            ALUMITE$TITLE_SCALE.scaleTitlePose(args);
        } finally {
            ALUMITE$TITLE.end(start);
        }
    }
}
