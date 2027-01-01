package cc.fascinated.fascinatedutils.systems.modules.impl.waypoint;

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
 * The waypoint labels as a HUD element on the Minecraft 26.4.1 graphics extractor. The labels are projected and drawn by
 * {@link WaypointLabelLayer}; this class only binds the canvas to the frame's graphics and keeps the frame's delta tracker.
 */
public class WaypointLabelHudElement implements HudElement {
    private final Renderer2D canvas;
    private final WaypointLabelLayer layer;
    private DeltaTracker frameDeltaTracker;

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

    /**
     * Stores the frame's delta tracker so the label overlay can read the realtime delta when it is extracted.
     *
     * @param deltaTracker the frame's delta tracker
     */
    @Override
    public void update(DeltaTracker deltaTracker) {
        this.frameDeltaTracker = deltaTracker;
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {
        if (layer.prepare()) {
            canvas.rebind(graphics);
            layer.draw(frameDeltaTracker);
        }
    }
}
