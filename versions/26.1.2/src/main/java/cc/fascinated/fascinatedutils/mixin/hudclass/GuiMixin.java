package cc.fascinated.fascinatedutils.mixin.hudclass;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.titles.TitleScaleHooks;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Scales the title and subtitle when the titles module asks for it. On 26.1.2 the title is drawn by {@link Gui}
 * rather than the HUD class, so this is the 26.1.2 counterpart of the HUD title mixin.
 */
@Mixin(Gui.class)
public class GuiMixin {
    @Unique
    private static final PerfProbe.Section ALUMITE$TITLE = PerfProbe.INSTANCE.section("title.render");

    @Unique
    private static final TitleScaleHooks ALUMITE$TITLE_SCALE = new TitleScaleHooks();

    /**
     * Scales the title's pose by the titles module setting.
     *
     * @param args the arguments of the title's {@code scale} call
     */
    @ModifyArgs(method = "extractTitle", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;", ordinal = 0))
    private void alumite$scaleTitle(Args args) {
        long start = ALUMITE$TITLE.begin();
        try {
            ALUMITE$TITLE_SCALE.scaleTitlePose(args);
        } finally {
            ALUMITE$TITLE.end(start);
        }
    }

    /**
     * Scales the subtitle's pose by the titles module setting.
     *
     * @param args the arguments of the subtitle's {@code scale} call
     */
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
