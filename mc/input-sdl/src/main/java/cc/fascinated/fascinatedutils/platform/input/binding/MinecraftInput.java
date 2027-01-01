package cc.fascinated.fascinatedutils.platform.input.binding;

import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.sdl.SDLMouse;

import java.nio.FloatBuffer;

import static org.lwjgl.sdl.SDLKeycode.SDLK_ESCAPE;

public class MinecraftInput {
    public UiEvent.KeyPress keyPress(KeyEvent event) {
        return new UiEvent.KeyPress(physicalKey(event.key()), shortcutKey(event.shortcutKey()),
                modifiers(event.modifiers()), binding(InputConstants.getKey(event)));
    }

    public static Key physicalKey(int scancode) {
        return switch (scancode) {
            case InputConstants.KEY_ESCAPE -> Key.ESCAPE;
            case InputConstants.KEY_RETURN -> Key.ENTER;
            case InputConstants.KEY_NUMPADENTER -> Key.NUMPAD_ENTER;
            case InputConstants.KEY_SPACE -> Key.SPACE;
            case InputConstants.KEY_TAB -> Key.TAB;
            case InputConstants.KEY_BACKSPACE -> Key.BACKSPACE;
            case InputConstants.KEY_DELETE -> Key.DELETE;
            case InputConstants.KEY_LEFT -> Key.LEFT;
            case InputConstants.KEY_RIGHT -> Key.RIGHT;
            case InputConstants.KEY_UP -> Key.UP;
            case InputConstants.KEY_DOWN -> Key.DOWN;
            case InputConstants.KEY_HOME -> Key.HOME;
            case InputConstants.KEY_END -> Key.END;
            case InputConstants.KEY_PAGEUP -> Key.PAGE_UP;
            case InputConstants.KEY_PAGEDOWN -> Key.PAGE_DOWN;
            case InputConstants.KEY_A -> Key.A;
            case InputConstants.KEY_C -> Key.C;
            case InputConstants.KEY_F -> Key.F;
            case InputConstants.KEY_V -> Key.V;
            case InputConstants.KEY_X -> Key.X;
            case InputConstants.KEY_Y -> Key.Y;
            case InputConstants.KEY_Z -> Key.Z;
            default -> Key.UNKNOWN;
        };
    }

    static Key shortcutKey(int keycode) {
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

    public static int modifiers(int nativeModifiers) {
        int modifiers = 0;
        if ((nativeModifiers & InputConstants.MOD_SHIFT) != 0) {
            modifiers |= Modifiers.SHIFT;
        }
        if ((nativeModifiers & InputConstants.MOD_CONTROL) != 0) {
            modifiers |= Modifiers.CONTROL;
        }
        if ((nativeModifiers & InputConstants.MOD_ALT) != 0) {
            modifiers |= Modifiers.ALT;
        }
        if ((nativeModifiers & InputConstants.MOD_SUPER) != 0) {
            modifiers |= Modifiers.COMMAND;
        }
        return modifiers;
    }

    public static PointerButton pointerButton(int button) {
        return switch (button) {
            case InputConstants.MOUSE_BUTTON_LEFT -> PointerButton.LEFT;
            case InputConstants.MOUSE_BUTTON_RIGHT -> PointerButton.RIGHT;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> PointerButton.MIDDLE;
            default -> PointerButton.OTHER;
        };
    }

    public static InputBinding mouseBinding(int button) {
        return binding(InputConstants.Type.MOUSE.getOrCreate(button));
    }

    public UiEvent.PointerPress pointerPress(float pointerX, float pointerY, int button) {
        return new UiEvent.PointerPress(pointerX, pointerY, pointerButton(button), mouseBinding(button));
    }

    public UiEvent.PointerRelease pointerRelease(float pointerX, float pointerY, int button) {
        return new UiEvent.PointerRelease(pointerX, pointerY, pointerButton(button), mouseBinding(button));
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

    static InputBinding binding(InputConstants.Key key) {
        return new InputBinding(key.getName());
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
