package cc.fascinated.fascinatedutils.platform.input.text;

import net.minecraft.client.Minecraft;

/**
 * Text input and clipboard access for Minecraft 26.4.1, whose text input manager tracks the owner itself.
 */
public class MinecraftTextInput extends AbstractMinecraftTextInput {
    @Override
    protected void startTextInput(Object owner) {
        Minecraft.getInstance().textInputManager().startTextInput(owner);
    }

    @Override
    protected void stopTextInput(Object owner) {
        Minecraft.getInstance().textInputManager().stopTextInput(owner);
    }
}
