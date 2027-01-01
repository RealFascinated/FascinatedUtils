package cc.fascinated.fascinatedutils.systems.frame;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.common.timing.FrameCounter;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import net.minecraft.client.DeltaTracker;

/**
 * The version-independent part of the mod's GUI overlay pass: frame counting, the toast layer and ending the overlay frame.
 * Each version still creates its own draw context and submits the GUI, since those types differ by version.
 */
public class OverlayPassHooks {
    private Renderer2D toastCanvas;

    /**
     * Returns the real-time delta of a frame in seconds. Real time, because the game-time delta is 0 while a singleplayer
     * game is paused, which froze toasts and animations.
     *
     * @param deltaTracker the frame's delta tracker
     * @return the frame's real-time delta in seconds
     */
    public float deltaSeconds(DeltaTracker deltaTracker) {
        return deltaTracker.getRealtimeDeltaTicks() / 20f;
    }

    /**
     * Counts one overlay frame.
     */
    public void countFrame() {
        FrameCounter.getInstance().onFrame();
    }

    /**
     * Returns the canvas the toasts draw on, created on first use. The caller rebinds it to the frame's draw context.
     *
     * @return the toast canvas
     */
    public Renderer2D toastCanvas() {
        if (toastCanvas == null) {
            toastCanvas = new Renderer2D(AlumiteRuntime.INSTANCE.getTextService());
        }
        return toastCanvas;
    }

    /**
     * Draws the toasts on the bound canvas, then ends the overlay frame so input arriving before the next one sees the
     * overlays as live.
     *
     * @param canvas the canvas already bound to this frame's draw context
     * @param deltaSeconds the frame's real-time delta in seconds
     */
    public void renderToasts(Renderer2D canvas, float deltaSeconds) {
        UiScale uiScale = AlumiteRuntime.INSTANCE.getUiScale();
        AlumiteRuntime.INSTANCE.getToastManager().render(canvas, uiScale.screenWidth(), uiScale.screenHeight(), uiScale.screenPointerX(), uiScale.screenPointerY(), deltaSeconds);
        AlumiteRuntime.INSTANCE.getUiOverlays().endFrame();
    }
}
