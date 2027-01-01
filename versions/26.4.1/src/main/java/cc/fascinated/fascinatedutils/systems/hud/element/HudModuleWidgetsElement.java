package cc.fascinated.fascinatedutils.systems.hud.element;

import cc.fascinated.fascinatedutils.debug.HudFrameProfiler;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.systems.hud.layout.HudLayoutCanvas;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.debug.DebugOptionsScreen;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jspecify.annotations.NonNull;

public class HudModuleWidgetsElement implements HudElement {
    private DeltaTracker frameDeltaTracker;
    private final HudManager hudManager;
    private final UiScale uiScale;

    /**
     * Canvas that draws the HUD into the frame's draw context; rebound every frame.
     */
    private final Renderer2D canvas;

    /**
     * Creates the element that draws the HUD's module widgets as one Fabric HUD element.
     *
     * @param hudManager the HUD whose panels it draws
     * @param uiScale    the canvas scale the HUD is laid out on
     * @param textService the Minecraft text service the HUD draws text with
     */
    public HudModuleWidgetsElement(HudManager hudManager, UiScale uiScale, MinecraftTextService textService) {
        this.hudManager = hudManager;
        this.uiScale = uiScale;
        this.canvas = new Renderer2D(textService);
    }

    /**
     * Keeps the frame's delta tracker, which {@link #extractRenderState} reads for the realtime delta.
     *
     * @param deltaTracker the frame's delta tracker
     */
    @Override
    public void update(DeltaTracker deltaTracker) {
        this.frameDeltaTracker = deltaTracker;
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof DebugOptionsScreen) {
            return;
        }
        if (hudManager.isEditMode() || minecraft.debugEntries.isOverlayVisible()) {
            return;
        }

        ProfilerFiller profiler = Profiler.get();
        profiler.push("futils_hud_elements");
        // Real time, not game time: animations keep moving while the game is paused or ticking slowly.
        float deltaSeconds = frameDeltaTracker.getRealtimeDeltaTicks() / 20f;
        if (!(deltaSeconds >= 0f)) {
            deltaSeconds = 0f;
        }
        float canvasWidth = HudLayoutCanvas.width(uiScale);
        float canvasHeight = HudLayoutCanvas.height(uiScale);
        HudFrameProfiler hudProfiler = HudFrameProfiler.INSTANCE;
        canvas.rebind(graphics);
        hudProfiler.beginFrame(graphics.guiRenderState);
        long renderNanos = hudManager.renderHud(canvas, canvasWidth, canvasHeight, Math.clamp(deltaSeconds, 0f, 1f));
        hudProfiler.endSubmit(graphics.guiRenderState, renderNanos);
        profiler.pop();
    }
}
