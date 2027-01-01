package cc.fascinated.fascinatedutils.systems.hud.element;

import cc.fascinated.fascinatedutils.debug.HudFrameProfiler;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.systems.hud.layout.HudLayoutCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.debug.DebugOptionsScreen;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Draws the HUD's module widgets for one frame. The game-specific element extends this and supplies the graphics binding,
 * so the frame logic is written once for every game version.
 *
 * @param <G> the game's graphics type the HUD is drawn into
 */
public abstract class HudModuleWidgetsElementBase<G> {
    private final HudManager hudManager;
    private final UiScale uiScale;

    /**
     * Canvas that draws the HUD into the frame's draw context; rebound every frame.
     */
    protected final Renderer2D canvas;

    /**
     * Creates the base that draws the HUD's module widgets.
     *
     * @param hudManager   the HUD whose panels it draws
     * @param uiScale      the canvas scale the HUD is laid out on
     * @param textService  the Minecraft text service the HUD draws text with
     */
    protected HudModuleWidgetsElementBase(HudManager hudManager, UiScale uiScale, MinecraftTextService textService) {
        this.hudManager = hudManager;
        this.uiScale = uiScale;
        this.canvas = new Renderer2D(textService);
    }

    /**
     * Points the HUD canvas at this frame's graphics, so the panels draw into it.
     *
     * @param graphics the graphics of the current frame
     */
    protected abstract void rebindCanvas(G graphics);

    /**
     * Opens a new render stratum on the graphics, so the HUD's submissions draw above or below the world in order.
     *
     * @param graphics the graphics of the current frame
     */
    protected abstract void nextStratum(G graphics);

    /**
     * Draws the module widgets for one frame, unless the debug options screen, edit mode or the debug overlay hides them.
     *
     * @param graphics             the graphics of the current frame
     * @param realtimeDeltaTicks   the realtime ticks since the last frame, used for widget animations
     */
    protected void drawFrame(G graphics, float realtimeDeltaTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (GuiScreens.currentScreen() instanceof DebugOptionsScreen) {
            return;
        }
        if (hudManager.isEditMode() || minecraft.debugEntries.isOverlayVisible()) {
            return;
        }

        ProfilerFiller profiler = Profiler.get();
        profiler.push("futils_hud_elements");
        // Real time, not game time: animations keep moving while the game is paused or ticking slowly.
        float deltaSeconds = realtimeDeltaTicks / 20f;
        if (!(deltaSeconds >= 0f)) {
            deltaSeconds = 0f;
        }
        float canvasWidth = HudLayoutCanvas.width(uiScale);
        float canvasHeight = HudLayoutCanvas.height(uiScale);
        HudFrameProfiler hudProfiler = HudFrameProfiler.INSTANCE;
        rebindCanvas(graphics);
        if (hudProfiler.beginFrame()) {
            nextStratum(graphics);
        }
        long renderNanos = hudManager.renderHud(canvas, canvasWidth, canvasHeight, Math.clamp(deltaSeconds, 0f, 1f));
        if (hudProfiler.endSubmit(renderNanos)) {
            nextStratum(graphics);
        }
        profiler.pop();
    }
}
