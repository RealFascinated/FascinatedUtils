package cc.fascinated.fascinatedutils.platform.gui.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;

import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TextServiceTest {
    @Test
    void textServiceAcceptsAdventureComponents() {
        BiFunction<TextService, Component, TextLine> layout = TextService::component;
        TextComponent component = Component.text("Alumite");

        assertNotNull(layout);
        assertEquals("Alumite", component.content());
    }
}
