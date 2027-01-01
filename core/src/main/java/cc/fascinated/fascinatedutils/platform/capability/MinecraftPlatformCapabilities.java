package cc.fascinated.fascinatedutils.platform.capability;

import java.util.Optional;

/**
 * Capabilities of Minecraft 26.3, which provides every optimisation the mod knows about.
 */
public class MinecraftPlatformCapabilities implements PlatformCapabilities {
    /**
     * Reports every capability as supported on this version.
     *
     * @param capability the capability to query
     * @return an empty optional, because nothing is unavailable on 26.3
     */
    @Override
    public Optional<String> unavailableReason(Capability capability) {
        return Optional.empty();
    }
}
