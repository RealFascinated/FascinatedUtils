package cc.fascinated.fascinatedutils.debug.integration.tests.gui;

import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;

import java.util.EnumSet;

public class MinecraftInputTest extends InputChecks {
    public void verify() {
        mapsAllSupportedKeysAndRoundTripsTheirBindings();
        checkMouseButtons(0, "left", "right", "middle", "4", "5", "6", "7", "8");
        checkModifiersAndExtraKeys();
        assertEquals(Modifiers.CONTROL | Modifiers.SHIFT, MinecraftInput.modifiers(InputConstants.MOD_CONTROL | InputConstants.MOD_SHIFT | InputConstants.MOD_CAPS_LOCK));
    }

    private void mapsAllSupportedKeysAndRoundTripsTheirBindings() {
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
            checkKey(entry.key(), name, new KeyEvent(nativeKey.getValue(), 0, 0));
            covered.add(entry.key());
        }
        assertEquals(EnumSet.complementOf(EnumSet.of(Key.UNKNOWN)), covered);

        // GLFW reports keys it cannot identify as keysym -1; vanilla keeps their scancode as the binding.
        UiEvent.KeyPress unidentifiedKey = input.keyPress(new KeyEvent(-1, 0, 0));
        assertEquals(Key.UNKNOWN, unidentifiedKey.key());
        assertEquals("scancode.0", unidentifiedKey.binding().name());
        assertSame(InputConstants.Type.SCANCODE.getOrCreate(0), InputConstants.getKey(unidentifiedKey.binding().name()));
    }

    private record KeyCase(Key key, String name) {}
}
