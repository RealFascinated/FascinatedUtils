package cc.fascinated.fascinatedutils.platform.input.text;

/**
 * Text input and clipboard access for Minecraft 1.21.11, which has no text input manager.
 */
public class MinecraftTextInput extends AbstractMinecraftTextInput {
    /**
     * Minecraft 1.21.11 has no text input manager: GLFW delivers typed characters to the focused widget without a start
     * or stop call, so there is nothing to toggle.
     *
     * @param owner the component requesting text input
     */
    @Override
    protected void startTextInput(Object owner) {
    }

    /**
     * Minecraft 1.21.11 has no text input manager, so there is nothing to stop.
     *
     * @param owner the component that asked to stop text input
     */
    @Override
    protected void stopTextInput(Object owner) {
    }
}
