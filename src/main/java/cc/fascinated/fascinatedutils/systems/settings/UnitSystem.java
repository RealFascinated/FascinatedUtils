package cc.fascinated.fascinatedutils.systems.settings;

import lombok.Getter;
import net.minecraft.client.resources.language.I18n;

/**
 * The global unit system used wherever Alumite shows a distance or speed.
 * One block is treated as one metre, so imperial values are derived from metres per second.
 */
@Getter
public enum UnitSystem {
    METRIC("alumite.setting.units.metric", "alumite.module.speed.hud.unit", 1d),
    IMPERIAL("alumite.setting.units.imperial", "alumite.module.speed.hud.unit_imperial", 2.2369362920544d);

    private final String translationKey;
    /**
     * The translation key of the speed unit label shown next to a speed value.
     */
    private final String speedUnitTranslationKey;
    /**
     * The factor that converts metres per second (blocks per second) into this system's speed unit.
     */
    private final double speedFactor;

    UnitSystem(String translationKey, String speedUnitTranslationKey, double speedFactor) {
        this.translationKey = translationKey;
        this.speedUnitTranslationKey = speedUnitTranslationKey;
        this.speedFactor = speedFactor;
    }

    /**
     * Resolves the localized label for this unit system.
     *
     * @return the translated display name
     */
    public String displayName() {
        return I18n.get(translationKey);
    }

    /**
     * Resolves the localized speed unit label for this unit system.
     *
     * @return the translated speed unit, e.g. {@code b/s} or {@code mph}
     */
    public String speedUnitName() {
        return I18n.get(speedUnitTranslationKey);
    }

    /**
     * Converts a speed measured in blocks per second into this unit system.
     *
     * @param blocksPerSecond the speed in blocks per second
     * @return the speed in this unit system's speed unit
     */
    public float convertSpeed(float blocksPerSecond) {
        return (float) (blocksPerSecond * speedFactor);
    }
}
