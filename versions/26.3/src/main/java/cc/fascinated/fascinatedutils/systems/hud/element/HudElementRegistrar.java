package cc.fascinated.fascinatedutils.systems.hud.element;

import cc.fascinated.fascinatedutils.systems.modules.impl.waypoint.WaypointLabelHudElement;
import cc.fascinated.fascinatedutils.systems.titles.TitleScaleHooks;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import java.util.function.BooleanSupplier;

/**
 * Registers the mod's HUD elements with Fabric's HUD element registry. The registration logic lives in
 * {@link HudElementRegistrarBase}; this class only supplies the vanilla element wrapper for this game version.
 */
public class HudElementRegistrar extends HudElementRegistrarBase {
    private static final HudElementRegistrar INSTANCE = new HudElementRegistrar();

    /**
     * Registers the module HUD widgets element and the waypoint label element with Fabric's HUD element registry.
     *
     * @param moduleWidgets  the module HUD widgets element
     * @param waypointLabels the waypoint label element
     */
    public static void register(HudModuleWidgetsElement moduleWidgets, WaypointLabelHudElement waypointLabels) {
        INSTANCE.registerElements(moduleWidgets, waypointLabels, VanillaHudElements.MOB_EFFECTS);
    }

    @Override
    protected HudElement wrapVanilla(HudElement vanilla, BooleanSupplier hidden) {
        return (graphics, deltaTracker) -> {
            if (!hidden.getAsBoolean()) {
                vanilla.extractRenderState(graphics, deltaTracker);
            }
        };
    }

    @Override
    protected HudElement wrapTitle(HudElement vanilla, TitleScaleHooks titleScale) {
        return (graphics, deltaTracker) -> {
            graphics.pose().pushMatrix();
            titleScale.scaleAroundCentre(graphics.pose(), graphics.guiWidth(), graphics.guiHeight());
            vanilla.extractRenderState(graphics, deltaTracker);
            graphics.pose().popMatrix();
        };
    }
}
