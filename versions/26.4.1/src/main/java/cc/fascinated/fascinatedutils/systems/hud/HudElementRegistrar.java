package cc.fascinated.fascinatedutils.systems.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.BooleanSupplier;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.hud.HudModuleWidgetsElement;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.bossbar.BossbarModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.scoreboard.ScoreboardModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.StatusEffectsModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.waypoint.WaypointLabelHudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

/**
 * Registers the mod's HUD elements with Fabric's HUD element registry, and hides the vanilla elements that modules replace.
 */
public class HudElementRegistrar {
    private static final PerfProbe.Section SIDEBAR = PerfProbe.INSTANCE.section("scoreboard.sidebar");
    private static final PerfProbe.Section STATUS_EFFECTS = PerfProbe.INSTANCE.section("statuseffects.render");

    /**
     * Attaches the module HUD widgets element and the waypoint label element after the vanilla misc overlays, and replaces the
     * vanilla boss bar, scoreboard sidebar and status effects with versions that skip drawing while their module is on.
     */
    public static void register(HudModuleWidgetsElement moduleWidgets, WaypointLabelHudElement waypointLabels) {
        Identifier moduleHudWidgetsId = Identifier.fromNamespaceAndPath("alumite", "module_hud_widgets");
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, moduleHudWidgetsId, moduleWidgets);

        Identifier waypointLabelsId = Identifier.fromNamespaceAndPath("alumite", "waypoint_labels");
        HudElementRegistry.attachElementAfter(moduleHudWidgetsId, waypointLabelsId, waypointLabels);

        HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, vanilla -> wrapVanilla(vanilla, () -> ModuleRegistry.INSTANCE.isEnabled(BossbarModule.class)));
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, vanilla -> hideWhenModuleEnabled(vanilla, ScoreboardModule.class, SIDEBAR));
        HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, vanilla -> hideWhenModuleEnabled(vanilla, StatusEffectsModule.class, STATUS_EFFECTS));
    }

    /**
     * Wraps a vanilla HUD element so it is skipped while the given module is enabled.
     *
     * @param vanilla the vanilla element being replaced
     * @param moduleClass the module whose enabled state hides the element
     * @param section the profiler section timing the enabled check
     * @return the wrapped element
     */
    private static HudElement hideWhenModuleEnabled(HudElement vanilla, Class<? extends Module> moduleClass, PerfProbe.Section section) {
        return wrapVanilla(vanilla, () -> {
            long start = section.begin();
            try {
                return ModuleRegistry.INSTANCE.isEnabled(moduleClass);
            } finally {
                section.end(start);
            }
        });
    }

    /**
     * Wraps a vanilla HUD element so it is skipped while {@code hidden} returns true. The wrapper forwards
     * {@code update} so the vanilla element still receives each frame's delta tracker.
     *
     * @param vanilla the vanilla element being replaced
     * @param hidden  whether the element is hidden this frame
     * @return the wrapped element
     */
    private static HudElement wrapVanilla(HudElement vanilla, BooleanSupplier hidden) {
        return new HudElement() {
            @Override
            public void update(DeltaTracker deltaTracker) {
                vanilla.update(deltaTracker);
            }

            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics) {
                if (!hidden.getAsBoolean()) {
                    vanilla.extractRenderState(graphics);
                }
            }
        };
    }
}
