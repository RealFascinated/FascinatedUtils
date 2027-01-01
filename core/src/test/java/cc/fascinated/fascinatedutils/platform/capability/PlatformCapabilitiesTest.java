package cc.fascinated.fascinatedutils.platform.capability;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformCapabilitiesTest {
    @Test
    void aCapabilityIsSupportedWhenItHasNoUnavailableReason() {
        PlatformCapabilities capabilities = capability -> capability == Capability.IRIS_INTEGRATION
                ? Optional.of("alumite.test.iris_unavailable")
                : Optional.empty();

        assertTrue(capabilities.supports(Capability.ENTITY_CULLING));
        assertFalse(capabilities.supports(Capability.IRIS_INTEGRATION));
    }
}
