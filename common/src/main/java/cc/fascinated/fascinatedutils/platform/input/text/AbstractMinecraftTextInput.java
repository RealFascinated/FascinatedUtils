package cc.fascinated.fascinatedutils.platform.input.text;

import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/**
 * Clipboard access and text input switching shared by every Minecraft version. Each version's {@code MinecraftTextInput}
 * extends this class and implements the start and stop hooks with its own text input manager API.
 */
public abstract class AbstractMinecraftTextInput implements TextInput, Clipboard {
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
     * Starts or stops vanilla text input for an owner.
     *
     * @param owner the component requesting text input
     * @param active whether text input should be active
     */
    @Override
    public void setTextInputActive(Object owner, boolean active) {
        if (active) {
            startTextInput(owner);
        } else {
            stopTextInput(owner);
        }
    }

    /**
     * Starts vanilla text input on behalf of an owner.
     *
     * @param owner the component that requested text input
     */
    protected abstract void startTextInput(Object owner);

    /**
     * Stops vanilla text input on behalf of an owner.
     *
     * @param owner the component that asked to stop text input
     */
    protected abstract void stopTextInput(Object owner);
}
