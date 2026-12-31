package cc.fascinated.fascinatedutils.platform.capability;

import java.util.Optional;

/**
 * Reports which features the current platform can provide.
 */
public interface PlatformCapabilities {
    /**
     * Looks up why a capability is unavailable.
     *
     * @param capability the capability to query
     * @return a translation key for the reason, or an empty optional when supported
     */
    Optional<String> unavailableReason(Capability capability);

    /**
     * Checks whether the platform provides a capability.
     *
     * @param capability the capability to query
     * @return whether the capability is supported
     */
    default boolean supports(Capability capability) {
        return unavailableReason(capability).isEmpty();
    }
}
