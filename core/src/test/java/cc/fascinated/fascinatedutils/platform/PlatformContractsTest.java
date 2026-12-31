package cc.fascinated.fascinatedutils.platform;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformContractsTest {
    @Test
    void textServiceAcceptsAdventureComponents() {
        BiFunction<TextService, Component, TextLine> layout = TextService::component;
        TextComponent component = Component.text("Alumite");

        assertNotNull(layout);
        assertEquals("Alumite", component.content());
    }

    @Test
    void aCapabilityIsSupportedWhenItHasNoUnavailableReason() {
        PlatformCapabilities capabilities = capability -> capability == Capability.IRIS_INTEGRATION
                ? Optional.of("alumite.test.iris_unavailable")
                : Optional.empty();

        assertTrue(capabilities.supports(Capability.ENTITY_CULLING));
        assertFalse(capabilities.supports(Capability.IRIS_INTEGRATION));
    }
}
