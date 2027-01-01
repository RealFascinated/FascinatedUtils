package cc.fascinated.fascinatedutils.platform.input.binding;

import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class MinecraftInputTest {
    private final MinecraftInput input = new MinecraftInput();

    @Test
    void mapsAllSupportedKeysAndRoundTripsTheirBindings() {
        KeyCase[] cases = {
                new KeyCase(Key.ESCAPE, "escape"),
                new KeyCase(Key.ENTER, "enter"),
                new KeyCase(Key.NUMPAD_ENTER, "keypad.enter"),
                new KeyCase(Key.SPACE, "space"),
                new KeyCase(Key.TAB, "tab"),
                new KeyCase(Key.BACKSPACE, "backspace"),
                new KeyCase(Key.DELETE, "delete"),
                new KeyCase(Key.LEFT, "left"),
                new KeyCase(Key.RIGHT, "right"),
                new KeyCase(Key.UP, "up"),
                new KeyCase(Key.DOWN, "down"),
                new KeyCase(Key.HOME, "home"),
                new KeyCase(Key.END, "end"),
                new KeyCase(Key.PAGE_UP, "page.up"),
                new KeyCase(Key.PAGE_DOWN, "page.down"),
                new KeyCase(Key.A, "a"),
                new KeyCase(Key.C, "c"),
                new KeyCase(Key.F, "f"),
                new KeyCase(Key.V, "v"),
                new KeyCase(Key.X, "x"),
                new KeyCase(Key.Y, "y"),
                new KeyCase(Key.Z, "z")
        };
        EnumSet<Key> covered = EnumSet.noneOf(Key.class);
        for (KeyCase entry : cases) {
            String name = "key.keyboard." + entry.name();
            InputConstants.Key nativeKey = InputConstants.getKey(name);
            UiEvent.KeyPress event = input.keyPress(new KeyEvent(nativeKey.getValue(), 0, 0));
            assertEquals(entry.key(), event.key(), name);
            assertEquals(entry.key(), event.shortcut(), name);
            assertEquals(name, event.binding().name());
            assertSame(nativeKey, InputConstants.getKey(event.binding().name()));
            covered.add(entry.key());
        }
        assertEquals(EnumSet.complementOf(EnumSet.of(Key.UNKNOWN)), covered);

        // GLFW reports keys it cannot identify as keysym -1; vanilla keeps their scancode as the binding.
        UiEvent.KeyPress unidentifiedKey = input.keyPress(new KeyEvent(-1, 0, 0));
        assertEquals(Key.UNKNOWN, unidentifiedKey.key());
        assertEquals("scancode.0", unidentifiedKey.binding().name());
        assertSame(InputConstants.Type.SCANCODE.getOrCreate(0), InputConstants.getKey(unidentifiedKey.binding().name()));
    }

    @Test
    void keepsExtraMouseButtonsDistinctAndRoundTripsTheirNames() {
        // GLFW mouse buttons are 0-based: 0 left, 1 right, 2 middle, 3+ extra.
        PointerButton[] buttons = {PointerButton.LEFT, PointerButton.RIGHT, PointerButton.MIDDLE,
                PointerButton.OTHER, PointerButton.OTHER, PointerButton.OTHER, PointerButton.OTHER, PointerButton.OTHER};
        String[] names = {"left", "right", "middle", "4", "5", "6", "7", "8"};
        for (int index = 0; index < buttons.length; index++) {
            int nativeButton = index;
            UiEvent.PointerPress press = input.pointerPress(10, 20, nativeButton);
            UiEvent.PointerRelease release = input.pointerRelease(10, 20, nativeButton);
            assertEquals(buttons[index], press.button());
            assertEquals(press.button(), release.button());
            assertEquals("key.mouse." + names[index], press.binding().name());
            assertEquals(press.binding(), release.binding());
            assertSame(InputConstants.Type.MOUSE.getOrCreate(nativeButton), InputConstants.getKey(press.binding().name()));
        }
    }

    @Test
    void translatesModifiersAndKeepsExtraKeysUnknown() {
        assertEquals(Modifiers.CONTROL | Modifiers.SHIFT, MinecraftInput.modifiers(InputConstants.MOD_CONTROL | InputConstants.MOD_SHIFT | InputConstants.MOD_CAPS_LOCK));
        assertEquals(Modifiers.ALT, MinecraftInput.modifiers(InputConstants.MOD_ALT));
        assertEquals(Modifiers.COMMAND, MinecraftInput.modifiers(InputConstants.MOD_SUPER));
        for (String name : new String[]{"key.keyboard.right.shift", "key.keyboard.u", "key.keyboard.m", "key.keyboard.f12"}) {
            InputConstants.Key nativeKey = InputConstants.getKey(name);
            UiEvent.KeyPress extraKey = input.keyPress(new KeyEvent(nativeKey.getValue(), 0, 0));
            assertEquals(Key.UNKNOWN, extraKey.key());
            assertEquals(name, extraKey.binding().name());
            assertSame(nativeKey, InputConstants.getKey(extraKey.binding().name()));
        }
    }

    private record KeyCase(Key key, String name) {}
}
