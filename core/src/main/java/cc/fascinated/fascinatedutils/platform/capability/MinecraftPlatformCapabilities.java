package cc.fascinated.fascinatedutils.platform.capability;

import java.util.Optional;

/**
 * Capabilities of the 26.x versions, which provide every optimisation the mod knows about.
 */
public class MinecraftPlatformCapabilities implements PlatformCapabilities {
    /**
     * Reports every capability as supported on this version.
     *
     * @param capability the capability to query
     * @return an empty optional, because nothing is unavailable on these versions
     */
    @Override
    public Optional<String> unavailableReason(Capability capability) {
        return Optional.empty();
    }
}
