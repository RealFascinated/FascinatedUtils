package cc.fascinated.fascinatedutils.platform.input.binding;

import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

/**
 * Translates vanilla key, mouse and modifier events into the shared input types. The key and button tables are the same on
 * every version; each version supplies the shortcut key of a key event, because vanilla exposes that code differently.
 */
public abstract class AbstractMinecraftInput {
    /**
     * Converts a vanilla key event into a UI key press.
     *
     * @param event the vanilla key event
     * @return the key press with its physical key, shortcut key, modifiers and binding
     */
    public UiEvent.KeyPress keyPress(KeyEvent event) {
        return new UiEvent.KeyPress(physicalKey(event.key()), shortcutKey(event),
                modifiers(event.modifiers()), binding(InputConstants.getKey(event)));
    }

    /**
     * Returns the shared key that a key event triggers as a shortcut.
     *
     * @param event the vanilla key event
     * @return the shared key, or {@link Key#UNKNOWN} when it is outside the supported set
     */
    protected abstract Key shortcutKey(KeyEvent event);

    /**
     * Maps a key code to a shared key.
     *
     * @param keyCode the key code of this version's input layer
     * @return the shared key, or {@link Key#UNKNOWN} when it is outside the supported set
     */
    public static Key physicalKey(int keyCode) {
        return switch (keyCode) {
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

    /**
     * Translates vanilla modifier bits into the shared modifier bits.
     *
     * @param nativeModifiers the vanilla modifier bits
     * @return the shared modifier bits
     */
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

    /**
     * Maps a mouse button to a shared pointer button.
     *
     * @param button the vanilla mouse button index
     * @return the shared pointer button, or {@link PointerButton#OTHER} for extra buttons
     */
    public static PointerButton pointerButton(int button) {
        return switch (button) {
            case InputConstants.MOUSE_BUTTON_LEFT -> PointerButton.LEFT;
            case InputConstants.MOUSE_BUTTON_RIGHT -> PointerButton.RIGHT;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> PointerButton.MIDDLE;
            default -> PointerButton.OTHER;
        };
    }

    /**
     * Builds the binding of a mouse button.
     *
     * @param button the vanilla mouse button index
     * @return the binding whose name round-trips through vanilla
     */
    public static InputBinding mouseBinding(int button) {
        return binding(InputConstants.Type.MOUSE.getOrCreate(button));
    }

    /**
     * Converts a mouse press into a UI pointer press.
     *
     * @param pointerX the pointer x position in GUI pixels
     * @param pointerY the pointer y position in GUI pixels
     * @param button   the vanilla mouse button index
     * @return the pointer press
     */
    public UiEvent.PointerPress pointerPress(float pointerX, float pointerY, int button) {
        return new UiEvent.PointerPress(pointerX, pointerY, pointerButton(button), mouseBinding(button));
    }

    /**
     * Converts a mouse release into a UI pointer release.
     *
     * @param pointerX the pointer x position in GUI pixels
     * @param pointerY the pointer y position in GUI pixels
     * @param button   the vanilla mouse button index
     * @return the pointer release
     */
    public UiEvent.PointerRelease pointerRelease(float pointerX, float pointerY, int button) {
        return new UiEvent.PointerRelease(pointerX, pointerY, pointerButton(button), mouseBinding(button));
    }

    /**
     * Checks whether the vanilla sprint key is held, for the flight speed boost. With toggle sprint off, the sprint key mapping's
     * held state is the physical state, so it is read directly. With toggle sprint on, that state means "toggled", so the bound
     * key is polled instead.
     *
     * @param client the Minecraft client
     * @return whether the sprint key is held
     */
    public static boolean isSprintPhysicallyHeld(Minecraft client) {
        if (client.options == null) {
            return false;
        }
        if (!client.options.toggleSprint().get()) {
            return client.options.keySprint.isDown();
        }
        return MinecraftInput.isBoundKeyPhysicallyHeld(client.options.keySprint);
    }

    /**
     * Wraps a vanilla key as a shared binding.
     *
     * @param key the vanilla key
     * @return the binding whose name is the vanilla key name
     */
    static InputBinding binding(InputConstants.Key key) {
        return new InputBinding(key.getName());
    }
}
