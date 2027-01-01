package cc.fascinated.fascinatedutils.platform.capability;

import java.util.Optional;

/**
 * Capabilities of Minecraft 1.21.11. An optimisation is reported available only once its 1.21.11 port is wired into the
 * build; the rest stay locked with the reason so their settings do not silently do nothing.
 */
public class Minecraft1211PlatformCapabilities implements PlatformCapabilities {
    /**
     * Looks up the translation key explaining why a capability is unavailable on 1.21.11.
     *
     * @param capability the capability to query
     * @return the translation key of the reason, or an empty optional when the capability is ported
     */
    @Override
    public Optional<String> unavailableReason(Capability capability) {
        return switch (capability) {
            case ENTITY_CULLING, ENTITY_TICK_SKIP, PARTICLE_CULLING, ASYNC_PARTICLE_TICK, WEATHER_CACHE, BACK_FACE_CULLING, IRIS_INTEGRATION -> Optional.empty();
            case BLOCK_MODEL_CACHE -> Optional.of("alumite.capability.block_model_cache.unavailable");
        };
    }
}
