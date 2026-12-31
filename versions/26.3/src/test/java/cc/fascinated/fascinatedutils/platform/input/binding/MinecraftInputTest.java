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
import static org.lwjgl.sdl.SDLKeycode.SDLK_ESCAPE;

class MinecraftInputTest {
    private final MinecraftInput input = new MinecraftInput();
    @Test
    void mapsAllPhysicalAndShortcutKeysAndRoundTripsTheirBindings() {
        KeyCase[] cases = {
                new KeyCase(Key.UNKNOWN, "unknown", 0),
                new KeyCase(Key.ESCAPE, "escape", SDLK_ESCAPE),
                new KeyCase(Key.ENTER, "enter", InputConstants.KEYCODE_RETURN),
                new KeyCase(Key.NUMPAD_ENTER, "keypad.enter", InputConstants.KEYCODE_NUMPADENTER),
                new KeyCase(Key.SPACE, "space", InputConstants.KEYCODE_SPACE),
                new KeyCase(Key.TAB, "tab", InputConstants.KEYCODE_TAB),
                new KeyCase(Key.BACKSPACE, "backspace", InputConstants.KEYCODE_BACKSPACE),
                new KeyCase(Key.DELETE, "delete", InputConstants.KEYCODE_DELETE),
                new KeyCase(Key.LEFT, "left", InputConstants.KEYCODE_LEFT),
                new KeyCase(Key.RIGHT, "right", InputConstants.KEYCODE_RIGHT),
                new KeyCase(Key.UP, "up", InputConstants.KEYCODE_UP),
                new KeyCase(Key.DOWN, "down", InputConstants.KEYCODE_DOWN),
                new KeyCase(Key.HOME, "home", InputConstants.KEYCODE_HOME),
                new KeyCase(Key.END, "end", InputConstants.KEYCODE_END),
                new KeyCase(Key.PAGE_UP, "page.up", InputConstants.KEYCODE_PAGEUP),
                new KeyCase(Key.PAGE_DOWN, "page.down", InputConstants.KEYCODE_PAGEDOWN),
                new KeyCase(Key.A, "a", InputConstants.KEYCODE_A),
                new KeyCase(Key.C, "c", InputConstants.KEYCODE_C),
                new KeyCase(Key.F, "f", InputConstants.KEYCODE_F),
                new KeyCase(Key.V, "v", InputConstants.KEYCODE_V),
                new KeyCase(Key.X, "x", InputConstants.KEYCODE_X),
                new KeyCase(Key.Y, "y", InputConstants.KEYCODE_Y),
                new KeyCase(Key.Z, "z", InputConstants.KEYCODE_Z)
        };
        EnumSet<Key> covered = EnumSet.noneOf(Key.class);
        for (KeyCase entry : cases) {
            String name = "key.keyboard." + entry.name();
            InputConstants.Key nativeKey = InputConstants.getKey(name);
            UiEvent.KeyPress event = input.keyPress(new KeyEvent(nativeKey.getValue(), entry.keycode(), 0));
            assertEquals(entry.key(), event.key(), name);
            assertEquals(entry.key(), event.shortcut(), name);
            assertEquals(name, event.binding().name());
            assertSame(nativeKey, InputConstants.getKey(event.binding().name()));
            covered.add(entry.key());
        }
        assertEquals(EnumSet.allOf(Key.class), covered);
    }

    @Test
    void keepsExtraMouseButtonsDistinctAndRoundTripsTheirNames() {
        PointerButton[] buttons = {PointerButton.LEFT, PointerButton.MIDDLE, PointerButton.RIGHT,
                PointerButton.OTHER, PointerButton.OTHER, PointerButton.OTHER, PointerButton.OTHER, PointerButton.OTHER};
        String[] names = {"left", "middle", "right", "4", "5", "6", "7", "8"};
        for (int index = 0; index < buttons.length; index++) {
            int nativeButton = index + 1;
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
    void separatesLayoutShortcutsFromPhysicalKeysAndTranslatesModifiers() {
        UiEvent.KeyPress event = input.keyPress(new KeyEvent(InputConstants.KEY_Y, InputConstants.KEYCODE_Z,
                InputConstants.MOD_CONTROL | InputConstants.MOD_SHIFT | InputConstants.MOD_CAPS_LOCK));
        assertEquals(Key.Y, event.key());
        assertEquals(Key.Z, event.shortcut());
        assertEquals(Modifiers.CONTROL | Modifiers.SHIFT, event.modifiers());
        assertEquals("key.keyboard.y", event.binding().name());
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

    private record KeyCase(Key key, String name, int keycode) {}
}
