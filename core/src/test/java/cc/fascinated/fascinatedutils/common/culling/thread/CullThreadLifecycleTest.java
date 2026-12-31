package cc.fascinated.fascinatedutils.common.culling.thread;

import cc.fascinated.fascinatedutils.platform.capability.Capability;
import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class CullThreadLifecycleTest {
    /**
     * Checks that a setting the user has on still starts no cull thread when the platform lacks the capability.
     */
    @Test
    void unsupportedCapabilityStartsNoCullThread() {
        PlatformCapabilities unsupportedEverything = capability -> Optional.of("alumite.capability.entity_culling.unavailable");
        AtomicBoolean taskCreated = new AtomicBoolean();
        CullThreadLifecycle<CullWorker> lifecycle = new CullThreadLifecycle<>(
                () -> unsupportedEverything.supports(Capability.ENTITY_CULLING),
                () -> true,
                () -> {
                    taskCreated.set(true);
                    return null;
                },
                "FascinatedUtils-CapabilityTest",
                () -> {
                });

        lifecycle.onClientStarted();
        lifecycle.onClientTick();

        assertFalse(lifecycle.isThreadAlive());
        assertNull(lifecycle.getTask());
        assertFalse(taskCreated.get());
    }
}
