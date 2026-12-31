package cc.fascinated.fascinatedutils.platform.input.text;

import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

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

    @Override
    public void setTextInputActive(Object owner, boolean active) {
        if (active) {
            Minecraft.getInstance().textInputManager().startTextInput(owner);
        } else {
            Minecraft.getInstance().textInputManager().stopTextInput(owner);
        }
    }
}
