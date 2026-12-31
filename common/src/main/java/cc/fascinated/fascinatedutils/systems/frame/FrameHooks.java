package cc.fascinated.fascinatedutils.systems.frame;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.blur.BlurModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.hurtcam.HurtcamModule;
import net.minecraft.client.DeltaTracker;

import java.util.Optional;

/**
 * Frame-level module hooks shared by every version: the blur animation clock and the hurtcam tilt cancel. The frame mixins
 * only hook the vanilla methods and delegate here.
 */
public class FrameHooks {

    /**
     * Starts a frame for the blur module, so its per-frame state is reset before the frame is drawn.
     */
    public void beginBlurFrame() {
        BlurModule blurModule = ModuleRegistry.INSTANCE.getModule(BlurModule.class).orElse(null);
        if (blurModule != null) {
            blurModule.beginFrame();
        }
    }

    /**
     * Advances the blur animation once a frame is drawn. Uses real time, so the animation keeps moving while a singleplayer
     * game is paused.
     *
     * @param deltaTracker the frame's delta tracker
     */
    public void endBlurFrame(DeltaTracker deltaTracker) {
        BlurModule blurModule = ModuleRegistry.INSTANCE.getModule(BlurModule.class).orElse(null);
        if (blurModule != null) {
            blurModule.advanceAnimation(deltaTracker.getRealtimeDeltaTicks() / 20f);
        }
    }

    /**
     * Returns whether the hurtcam tilt must be cancelled for this frame.
     *
     * @return true when the hurtcam module is on and its cancel-animation option is enabled
     */
    public boolean cancelsHurtcamTilt() {
        Optional<HurtcamModule> module = ModuleRegistry.INSTANCE.getModule(HurtcamModule.class);
        if (module.isEmpty()) {
            return false;
        }
        HurtcamModule hurtcamModule = module.get();
        return hurtcamModule.isEnabled() && hurtcamModule.getCancelHurtcamAnimation().isEnabled();
    }
}
