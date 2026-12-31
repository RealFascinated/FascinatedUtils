package cc.fascinated.fascinatedutils.platform.input.text;

import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/**
 * Text input and clipboard access for Minecraft 26.2, whose text input manager has no owner tracking.
 */
public class MinecraftTextInput implements TextInput, Clipboard {
    @Override
    public Clipboard clipboard() {
        return this;
    }

    @Override
    public String read() {
        return Minecraft.getInstance().keyboardHandler.getClipboard();
    }

    @Override
    public void write(String text) {
        Minecraft.getInstance().keyboardHandler.setClipboard(text);
    }

    @Override
    public boolean isShortcutDown(int modifiers) {
        return (modifiers & Modifiers.CONTROL) != 0
                || Util.getPlatform() == Util.OS.OSX && (modifiers & Modifiers.COMMAND) != 0;
    }

    /**
     * Records whether an owner wants text input. Minecraft 1.21.11 has no text input manager: GLFW delivers typed
     * characters to the focused widget without a start or stop call, so there is nothing to toggle.
     *
     * @param owner the component requesting text input
     * @param active whether text input should be active
     */
    @Override
    public void setTextInputActive(Object owner, boolean active) {
    }
}
