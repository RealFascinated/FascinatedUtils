package cc.fascinated.fascinatedutils.platform.input.binding;

import cc.fascinated.fascinatedutils.client.keybind.KeyMappings;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Translates GLFW key and mouse events of Minecraft 1.21.11 through 26.2. GLFW reports one key code per key, so the
 * shortcut key is the physical key.
 */
public class MinecraftInput extends AbstractMinecraftInput {
    @Override
    protected Key shortcutKey(KeyEvent event) {
        return physicalKey(event.key());
    }

    /**
     * Polls the physical state of the key or mouse button that a key mapping is bound to.
     *
     * @param keyMapping the key mapping whose bound key is polled
     * @return whether its key or button is held
     */
    public static boolean isBoundKeyPhysicallyHeld(KeyMapping keyMapping) {
        Minecraft minecraftClient = Minecraft.getInstance();
        InputConstants.Key boundKey = KeyMappings.boundKey(keyMapping);
        return switch (boundKey.getType()) {
            case KEYSYM -> InputConstants.isKeyDown(minecraftClient.getWindow(), boundKey.getValue());
            case MOUSE -> GLFW.glfwGetMouseButton(minecraftClient.getWindow().handle(), boundKey.getValue()) == GLFW.GLFW_PRESS;
            // A scancode-only binding has no key code that GLFW can poll, so it cannot be held-checked here.
            case SCANCODE -> false;
        };
    }

    /**
     * Checks the physical state of a key for shortcuts that vanilla does not expose as key mappings.
     *
     * @param keyCode the key code in this platform's input layer
     * @return whether the key is held
     */
    public static boolean isKeyPhysicallyHeld(int keyCode) {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), keyCode);
    }
}
