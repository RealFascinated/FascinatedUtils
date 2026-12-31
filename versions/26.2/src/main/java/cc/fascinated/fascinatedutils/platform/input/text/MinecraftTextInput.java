package cc.fascinated.fascinatedutils.platform.input.text;

import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/**
 * Text input and clipboard access for Minecraft 26.2, whose text input manager has no owner tracking.
 */
public class MinecraftTextInput implements TextInput, Clipboard {
    /**
     * The owner that started the active text input, so only that owner can stop it.
     */
    private Object activeOwner;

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
     * Starts or stops vanilla text input for an owner. A stop from another owner is ignored, so one
     * text field cannot end the input another one started.
     *
     * @param owner the component requesting text input
     * @param active whether text input should be active
     */
    @Override
    public void setTextInputActive(Object owner, boolean active) {
        if (active) {
            activeOwner = owner;
            Minecraft.getInstance().textInputManager().startTextInput();
        } else if (activeOwner == owner) {
            activeOwner = null;
            Minecraft.getInstance().textInputManager().stopTextInput();
        }
    }
}
