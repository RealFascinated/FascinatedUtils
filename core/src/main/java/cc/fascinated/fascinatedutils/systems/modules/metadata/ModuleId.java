package cc.fascinated.fascinatedutils.systems.modules.metadata;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Every built-in module, each holding the key its settings are persisted under. The keys must stay stable across releases,
 * because changing one resets that module's saved settings.
 */
@Getter
@AllArgsConstructor
public enum ModuleId {
    ARMOR("armor"),
    BLOCK_OUTLINE("blockoutline"),
    BLUR("blur"),
    BOSSBAR("bossbar"),
    CHAT("chat"),
    CLOCK_WIDGET("clockwidget"),
    CONTAINER_PREVIEW("containerpreview"),
    COORDINATES_WIDGET("coordinateswidget"),
    CPS_WIDGET("cpswidget"),
    DAYS_COUNTER_WIDGET("dayscounterwidget"),
    FOG_CUSTOMIZER("fogcustomizer"),
    FPS_WIDGET("fpswidget"),
    FREELOOK("freelook"),
    FULLBRIGHT("fullbright"),
    HURTCAM("hurtcam"),
    HYPIXEL("hypixel"),
    INVENTORY_TWEAKS("inventorytweaks"),
    ITEM_TOOLTIP("itemtooltip"),
    MEMORY_WIDGET("memorywidget"),
    MOVEMENT("movement"),
    MUSIC("music"),
    PARTICLE_FILTER("particlefilter"),
    PING_WIDGET("pingwidget"),
    REACH_WIDGET("reachwidget"),
    SCOREBOARD("scoreboard"),
    SOUND_FILTER("soundfilter"),
    SPEED_WIDGET("speedwidget"),
    STATUS_EFFECTS("statuseffects"),
    SYSTEM_CPU_USAGE_WIDGET("systemcpuusagewidget"),
    TAB("tab"),
    TIME_CHANGER("timechanger"),
    TITLES("titles"),
    TPS_WIDGET("tpswidget"),
    TRANSLATION("translation"),
    VIBRANCY("vibrancy"),
    WAWLA_WIDGET("wawlawidget"),
    WAYPOINTS("waypoints"),
    WORLD_SIZE("worldsize"),
    ZOOM("zoom");

    /** The persisted key that settings and translation keys are built from. */
    private final String key;
}
