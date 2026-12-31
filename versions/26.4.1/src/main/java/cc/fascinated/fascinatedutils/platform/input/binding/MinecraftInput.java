package cc.fascinated.fascinatedutils.platform.input.binding;

import cc.fascinated.fascinatedutils.platform.input.key.Key;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.sdl.SDLMouse;

import java.nio.FloatBuffer;

import static org.lwjgl.sdl.SDLKeycode.SDLK_ESCAPE;

/**
 * Translates SDL key and mouse events of Minecraft 26.3 and later. SDL reports a shortcut key code of its own, which
 * {@link #keyFromShortcutKeycode(int)} maps, while the physical key comes from the scancode.
 */
public class MinecraftInput extends AbstractMinecraftInput {
    /**
     * Maps the SDL shortcut key code of a key event to a shared key.
     *
     * @param event the vanilla key event
     * @return the shared key, or {@link Key#UNKNOWN} when it is outside the supported set
     */
    @Override
    protected Key shortcutKey(KeyEvent event) {
        return keyFromShortcutKeycode(event.shortcutKey());
    }

    /**
     * Maps an SDL shortcut key code to a shared key.
     *
     * @param keycode the SDL shortcut key code
     * @return the shared key, or {@link Key#UNKNOWN} when it is outside the supported set
     */
    static Key keyFromShortcutKeycode(int keycode) {
        return switch (keycode) {
            case SDLK_ESCAPE -> Key.ESCAPE;
            case InputConstants.KEYCODE_RETURN -> Key.ENTER;
            case InputConstants.KEYCODE_NUMPADENTER -> Key.NUMPAD_ENTER;
            case InputConstants.KEYCODE_SPACE -> Key.SPACE;
            case InputConstants.KEYCODE_TAB -> Key.TAB;
            case InputConstants.KEYCODE_BACKSPACE -> Key.BACKSPACE;
            case InputConstants.KEYCODE_DELETE -> Key.DELETE;
            case InputConstants.KEYCODE_LEFT -> Key.LEFT;
            case InputConstants.KEYCODE_RIGHT -> Key.RIGHT;
            case InputConstants.KEYCODE_UP -> Key.UP;
            case InputConstants.KEYCODE_DOWN -> Key.DOWN;
            case InputConstants.KEYCODE_HOME -> Key.HOME;
            case InputConstants.KEYCODE_END -> Key.END;
            case InputConstants.KEYCODE_PAGEUP -> Key.PAGE_UP;
            case InputConstants.KEYCODE_PAGEDOWN -> Key.PAGE_DOWN;
            case InputConstants.KEYCODE_A -> Key.A;
            case InputConstants.KEYCODE_C -> Key.C;
            case InputConstants.KEYCODE_F -> Key.F;
            case InputConstants.KEYCODE_V -> Key.V;
            case InputConstants.KEYCODE_X -> Key.X;
            case InputConstants.KEYCODE_Y -> Key.Y;
            case InputConstants.KEYCODE_Z -> Key.Z;
            default -> Key.UNKNOWN;
        };
    }

    /**
     * Checks the physical state of the vanilla sprint binding, independently of toggle mode.
     *
     * @param client the Minecraft client
     * @return whether its key or button is held
     */
    public static boolean isSprintPhysicallyHeld(Minecraft client) {
        if (client.options == null) {
            return false;
        }
        InputConstants.Key boundKey = KeyMappingHelper.getBoundKeyOf(client.options.keySprint);
        return switch (boundKey.getType()) {
            case KEYBOARD -> InputConstants.isKeyDown(boundKey.getValue());
            case MOUSE -> (SDLMouse.SDL_GetMouseState((FloatBuffer) null, null) & (1 << (boundKey.getValue() - 1))) != 0;
        };
    }

    /**
     * Checks the physical state of a key for shortcuts that vanilla does not expose as key mappings.
     *
     * @param keyCode the key code in this platform's input layer
     * @return whether the key is held
     */
    public static boolean isKeyPhysicallyHeld(int keyCode) {
        return InputConstants.isKeyDown(keyCode);
    }
}
