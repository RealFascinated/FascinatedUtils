package cc.fascinated.fascinatedutils.platform.input.binding;

import cc.fascinated.fascinatedutils.client.keybind.KeyMappings;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import com.mojang.blaze3d.platform.InputConstants;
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
     * Checks the physical state of the vanilla sprint binding, independently of toggle mode.
     *
     * @param client the Minecraft client
     * @return whether its key or button is held
     */
    public static boolean isSprintPhysicallyHeld(Minecraft client) {
        if (client.options == null) {
            return false;
        }
        InputConstants.Key boundKey = KeyMappings.boundKey(client.options.keySprint);
        return switch (boundKey.getType()) {
            case KEYSYM -> InputConstants.isKeyDown(client.getWindow(), boundKey.getValue());
            case MOUSE -> GLFW.glfwGetMouseButton(client.getWindow().handle(), boundKey.getValue()) == GLFW.GLFW_PRESS;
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
