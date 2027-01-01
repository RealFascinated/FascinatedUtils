package cc.fascinated.fascinatedutils.systems.modules.impl.waypoint;

import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlays;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointRepository;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.NonNull;

/**
 * The waypoint labels as a HUD element on the Minecraft 26.x graphics extractor. The labels are projected and drawn by
 * {@link WaypointLabelLayer}; this class only binds the canvas to the frame's graphics.
 */
public class WaypointLabelHudElement implements HudElement {
    private final Renderer2D canvas;
    private final WaypointLabelLayer layer;

    /**
     * Creates the label element on its own canvas.
     *
     * @param uiOverlays         the overlay registry the labels draw through
     * @param uiScale            the canvas scale the labels are projected on
     * @param textService        the Minecraft text service the labels draw text with
     * @param waypointRepository the waypoints of the current world
     */
    public WaypointLabelHudElement(UiOverlays uiOverlays, UiScale uiScale, MinecraftTextService textService, WaypointRepository waypointRepository) {
        this.canvas = new Renderer2D(textService);
        this.layer = new WaypointLabelLayer(canvas, uiOverlays, uiScale, waypointRepository);
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, @NonNull DeltaTracker tickCounter) {
        if (layer.prepare()) {
            canvas.rebind(graphics);
            layer.draw(tickCounter);
        }
    }
}
