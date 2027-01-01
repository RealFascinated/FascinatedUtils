package cc.fascinated.fascinatedutils.debug.integration.tests.gui;

import cc.fascinated.fascinatedutils.debug.integration.run.version.IntegrationVersionCalls;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;

public abstract class InputChecks {
    protected final MinecraftInput input = new MinecraftInput();

    protected void checkKey(Key expected, String name, KeyEvent keyEvent) {
        UiEvent.KeyPress event = input.keyPress(keyEvent);
        assertEquals(expected, event.key(), name);
        assertEquals(expected, event.shortcut(), name);
        assertEquals(name, event.binding().name());
        assertSame(InputConstants.getKey(name), InputConstants.getKey(event.binding().name()));
    }

    protected void checkMouseButtons(int firstButton, String... names) {
        for (int index = 0; index < names.length; index++) {
            int nativeButton = firstButton + index;
            PointerButton button = switch (names[index]) {
                case "left" -> PointerButton.LEFT;
                case "right" -> PointerButton.RIGHT;
                case "middle" -> PointerButton.MIDDLE;
                default -> PointerButton.OTHER;
            };
            UiEvent.PointerPress press = input.pointerPress(10, 20, nativeButton);
            UiEvent.PointerRelease release = input.pointerRelease(10, 20, nativeButton);
            assertEquals(button, press.button());
            assertEquals(press.button(), release.button());
            assertEquals("key.mouse." + names[index], press.binding().name());
            assertEquals(press.binding(), release.binding());
            assertSame(InputConstants.Type.MOUSE.getOrCreate(nativeButton), InputConstants.getKey(press.binding().name()));
        }
    }

    protected void checkModifiersAndExtraKeys() {
        assertEquals(Modifiers.ALT, MinecraftInput.modifiers(InputConstants.MOD_ALT));
        assertEquals(Modifiers.COMMAND, MinecraftInput.modifiers(InputConstants.MOD_SUPER));
        for (String name : new String[]{"key.keyboard.right.shift", "key.keyboard.u", "key.keyboard.m", "key.keyboard.f12"}) {
            InputConstants.Key nativeKey = InputConstants.getKey(name);
            UiEvent.KeyPress extraKey = input.keyPress(IntegrationVersionCalls.INSTANCE.keyEvent(nativeKey.getValue(), 0, 0));
            assertEquals(Key.UNKNOWN, extraKey.key());
            assertEquals(name, extraKey.binding().name());
            assertSame(nativeKey, InputConstants.getKey(extraKey.binding().name()));
        }
    }

    protected void assertEquals(Object expected, Object actual, String... context) {
        if (!expected.equals(actual)) {
            throw new AssertionError(String.join(" ", context) + " expected " + expected + ", got " + actual);
        }
    }

    protected void assertSame(Object expected, Object actual) {
        if (expected != actual) {
            throw new AssertionError("Binding did not round-trip: " + expected);
        }
    }
}
