package cc.fascinated.fascinatedutils.platform.input.text;

import net.minecraft.client.Minecraft;

/**
 * Text input and clipboard access for Minecraft 26.1.2, whose text input manager has no owner tracking.
 */
public class MinecraftTextInput extends AbstractMinecraftTextInput {
    /**
     * The owner that started the active text input, so only that owner can stop it.
     */
    private Object activeOwner;

    @Override
    protected void startTextInput(Object owner) {
        activeOwner = owner;
        Minecraft.getInstance().textInputManager().startTextInput();
    }

    /**
     * Stops text input only when the owner is the one that started it, so one text field cannot end the input another
     * one started.
     *
     * @param owner the component that asked to stop text input
     */
    @Override
    protected void stopTextInput(Object owner) {
        if (activeOwner == owner) {
            activeOwner = null;
            Minecraft.getInstance().textInputManager().stopTextInput();
        }
    }
}
