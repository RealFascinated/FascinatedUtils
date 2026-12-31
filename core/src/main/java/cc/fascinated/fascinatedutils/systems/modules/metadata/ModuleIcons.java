package cc.fascinated.fascinatedutils.systems.modules.metadata;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import java.util.HashMap;
import java.util.function.Consumer;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;

import java.util.List;
import java.util.Map;

/**
 * Resolves the white glyph sprite for each module so the module menu has crisp, tintable icons at any size.
 */
public class ModuleIcons {
    private static final List<String> SLUGS = List.of(
            "armor_hud", "block_outline", "blur", "bossbar", "clock", "coordinates", "cps", "days_counter", "debug",
            "fog_customizer", "fps", "freelook", "fullbright", "hurtcam", "hypixel", "inventory_tweaks", "item_tooltip",
            "mcutils", "movement", "music", "particle_filter", "ping", "process_memory", "reach", "scoreboard",
            "sound_filter", "speed", "status_effects", "system_cpu_usage", "tab", "time_changer", "titles", "tps",
            "zoom", "waypoints", "world_size", "vibrancy", "hud", "general");

    private static final Map<ModuleId, String> SLUGS_BY_MODULE_ID = Map.ofEntries(
            Map.entry(ModuleId.ITEM_TOOLTIP, "item_tooltip"),
            Map.entry(ModuleId.FREELOOK, "freelook"),
            Map.entry(ModuleId.BLOCK_OUTLINE, "block_outline"),
            Map.entry(ModuleId.ZOOM, "zoom"),
            Map.entry(ModuleId.BLUR, "blur"),
            Map.entry(ModuleId.FOG_CUSTOMIZER, "fog_customizer"),
            Map.entry(ModuleId.WORLD_SIZE, "world_size"),
            Map.entry(ModuleId.FULLBRIGHT, "fullbright"),
            Map.entry(ModuleId.HURTCAM, "hurtcam"),
            Map.entry(ModuleId.INVENTORY_TWEAKS, "inventory_tweaks"),
            Map.entry(ModuleId.TAB, "tab"),
            Map.entry(ModuleId.BOSSBAR, "bossbar"),
            Map.entry(ModuleId.SOUND_FILTER, "sound_filter"),
            Map.entry(ModuleId.PARTICLE_FILTER, "particle_filter"),
            Map.entry(ModuleId.TIME_CHANGER, "time_changer"),
            Map.entry(ModuleId.TITLES, "titles"),
            Map.entry(ModuleId.VIBRANCY, "vibrancy"),
            Map.entry(ModuleId.TPS_WIDGET, "tps"),
            Map.entry(ModuleId.SPEED_WIDGET, "speed"),
            Map.entry(ModuleId.DAYS_COUNTER_WIDGET, "days_counter"),
            Map.entry(ModuleId.MUSIC, "music"),
            Map.entry(ModuleId.ARMOR, "armor_hud"),
            Map.entry(ModuleId.MCUTILS, "mcutils"),
            Map.entry(ModuleId.STATUS_EFFECTS, "status_effects"),
            Map.entry(ModuleId.MEMORY_WIDGET, "process_memory"),
            Map.entry(ModuleId.COORDINATES_WIDGET, "coordinates"),
            Map.entry(ModuleId.HYPIXEL, "hypixel"),
            Map.entry(ModuleId.PING_WIDGET, "ping"),
            Map.entry(ModuleId.CPS_WIDGET, "cps"),
            Map.entry(ModuleId.FPS_WIDGET, "fps"),
            Map.entry(ModuleId.MOVEMENT, "movement"),
            Map.entry(ModuleId.REACH_WIDGET, "reach"),
            Map.entry(ModuleId.CLOCK_WIDGET, "clock"),
            Map.entry(ModuleId.SYSTEM_CPU_USAGE_WIDGET, "system_cpu_usage"),
            Map.entry(ModuleId.SCOREBOARD, "scoreboard"),
            Map.entry(ModuleId.WAYPOINTS, "waypoints"));

    public static final ModuleIcons INSTANCE = new ModuleIcons();

    private final Map<String, TextureRef> icons = new HashMap<>();

    /**
     * Creates the reusable texture handles for module icons.
     *
     * @param assets the GUI resource handles
     */
    public void initialize(GuiAssets assets) {
        for (String slug : SLUGS) {
            icons.put(slug, assets.texture(assetId(slug)));
        }
    }

    /**
     * Registers every module icon sprite as a standalone texture.
     *
     * @param register registers the icon by its asset name
     */
    public void loadTextures(Consumer<AssetId> register) {
        for (String slug : SLUGS) {
            register.accept(assetId(slug));
        }
    }

    private AssetId assetId(String slug) {
        return new AssetId(BuildInfo.MOD_ID, "ui/module/" + slug);
    }

    /**
     * Finds the icon sprite for a module, falling back to its category icon.
     *
     * @param module the module to represent
     * @return the sprite identifier, never null
     */
    public TextureRef iconFor(Module module) {
        String slug = SLUGS_BY_MODULE_ID.get(module.getModuleId());
        if (slug == null) {
            slug = module.getCategory() == ModuleCategory.HUD ? "hud" : "general";
        }
        return icons.get(slug);
    }

}
