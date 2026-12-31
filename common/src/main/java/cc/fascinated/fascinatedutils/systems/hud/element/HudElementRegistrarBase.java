package cc.fascinated.fascinatedutils.systems.hud.element;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.titles.TitleScaleHooks;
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

import java.util.function.BooleanSupplier;

/**
 * Registers the mod's HUD elements with Fabric's HUD element registry, and hides the vanilla elements that modules replace.
 * The game-specific registrar extends this and supplies the wrapper that hides a vanilla element, because the element's
 * render method differs between game versions.
 */
public abstract class HudElementRegistrarBase {
    private static final PerfProbe.Section SIDEBAR = PerfProbe.INSTANCE.section("scoreboard.sidebar");
    private static final PerfProbe.Section STATUS_EFFECTS = PerfProbe.INSTANCE.section("statuseffects.render");
    private static final TitleScaleHooks TITLE_SCALE = new TitleScaleHooks();

    /**
     * Wraps a vanilla HUD element so it is skipped while {@code hidden} returns true.
     *
     * @param vanilla the vanilla element being replaced
     * @param hidden  whether the element is hidden this frame
     * @return the wrapped element
     */
    protected abstract HudElement wrapVanilla(HudElement vanilla, BooleanSupplier hidden);

    /**
     * Wraps the vanilla title and subtitle element so it is drawn scaled about the screen centre by the titles module setting.
     *
     * @param vanilla    the vanilla title and subtitle element being replaced
     * @param titleScale the scaler that applies the titles module factor to the element's pose
     * @return the wrapped element
     */
    protected abstract HudElement wrapTitle(HudElement vanilla, TitleScaleHooks titleScale);

    /**
     * Attaches the module HUD widgets element and the waypoint label element after the vanilla misc overlays, and replaces the
     * vanilla boss bar, scoreboard sidebar and status effects with versions that skip drawing while their module is on, and
     * scales the vanilla title and subtitle by the titles module setting.
     *
     * @param moduleWidgets   the module HUD widgets element drawn after the misc overlays
     * @param waypointLabels  the waypoint label element drawn after the module HUD widgets
     * @param mobEffectsId    the id of the vanilla status effects element, which differs between game versions
     */
    protected final void registerElements(HudModuleWidgetsElement moduleWidgets, WaypointLabelHudElement waypointLabels, Identifier mobEffectsId) {
        Identifier moduleHudWidgetsId = Identifier.fromNamespaceAndPath("alumite", "module_hud_widgets");
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, moduleHudWidgetsId, moduleWidgets);

        Identifier waypointLabelsId = Identifier.fromNamespaceAndPath("alumite", "waypoint_labels");
        HudElementRegistry.attachElementAfter(moduleHudWidgetsId, waypointLabelsId, waypointLabels);

        HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, vanilla -> wrapVanilla(vanilla, () -> ModuleRegistry.INSTANCE.isEnabled(BossbarModule.class)));
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, vanilla -> hideWhenModuleEnabled(vanilla, ScoreboardModule.class, SIDEBAR));
        HudElementRegistry.replaceElement(mobEffectsId, vanilla -> hideWhenModuleEnabled(vanilla, StatusEffectsModule.class, STATUS_EFFECTS));
        HudElementRegistry.replaceElement(VanillaHudElements.TITLE_AND_SUBTITLE, vanilla -> wrapTitle(vanilla, TITLE_SCALE));
    }

    /**
     * Wraps a vanilla HUD element so it is skipped while the given module is enabled.
     *
     * @param vanilla     the vanilla element being replaced
     * @param moduleClass the module whose enabled state hides the element
     * @param section     the profiler section timing the enabled check
     * @return the wrapped element
     */
    private HudElement hideWhenModuleEnabled(HudElement vanilla, Class<? extends Module> moduleClass, PerfProbe.Section section) {
        return wrapVanilla(vanilla, () -> {
            long start = section.begin();
            try {
                return ModuleRegistry.INSTANCE.isEnabled(moduleClass);
            } finally {
                section.end(start);
            }
        });
    }
}
