package cc.fascinated.fascinatedutils.platform.capability;

import java.util.Optional;

/**
 * Capabilities of Minecraft 1.21.11. Every optimisation is reported unavailable until its 1.21.11 port is wired into the
 * build, so the settings that depend on it are locked with the reason instead of silently doing nothing.
 */
public class Minecraft1211PlatformCapabilities implements PlatformCapabilities {
    /**
     * Looks up the translation key explaining why a capability is unavailable on 1.21.11.
     *
     * @param capability the capability to query
     * @return the translation key of the reason, which is always present on 1.21.11
     */
    @Override
    public Optional<String> unavailableReason(Capability capability) {
        return Optional.of(switch (capability) {
            case ENTITY_CULLING -> "alumite.capability.entity_culling.unavailable";
            case ENTITY_TICK_SKIP -> "alumite.capability.entity_tick_skip.unavailable";
            case BLOCK_MODEL_CACHE -> "alumite.capability.block_model_cache.unavailable";
            case ASYNC_PARTICLE_TICK -> "alumite.capability.async_particle_tick.unavailable";
            case PARTICLE_CULLING -> "alumite.capability.particle_culling.unavailable";
            case WEATHER_CACHE -> "alumite.capability.weather_cache.unavailable";
            case BACK_FACE_CULLING -> "alumite.capability.back_face_culling.unavailable";
            case IRIS_INTEGRATION -> "alumite.capability.iris_integration.unavailable";
        });
    }
}
