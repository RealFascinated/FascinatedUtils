package cc.fascinated.fascinatedutils.systems.hud.element;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import org.jspecify.annotations.NonNull;

/**
 * Draws the HUD's module widgets as one Fabric HUD element. The frame logic lives in {@link HudModuleWidgetsElementBase}.
 */
public class HudModuleWidgetsElement extends HudModuleWidgetsElementBase<GuiGraphicsExtractor> implements HudElement {

    /**
     * Creates the element that draws the HUD's module widgets as one Fabric HUD element.
     *
     * @param hudManager  the HUD whose panels it draws
     * @param uiScale     the canvas scale the HUD is laid out on
     * @param textService the Minecraft text service the HUD draws text with
     */
    public HudModuleWidgetsElement(HudManager hudManager, UiScale uiScale, MinecraftTextService textService) {
        super(hudManager, uiScale, textService);
    }

    private DeltaTracker frameDeltaTracker;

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
        drawFrame(graphics, frameDeltaTracker.getRealtimeDeltaTicks());
    }

    @Override
    protected void rebindCanvas(GuiGraphicsExtractor graphics) {
        canvas.rebind(graphics);
    }

    @Override
    protected void nextStratum(GuiGraphicsExtractor graphics) {
        graphics.guiRenderState.nextStratum();
    }
}
