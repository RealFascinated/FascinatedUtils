package cc.fascinated.fascinatedutils.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;

/**
 * Version seam for Fabric's key mapping API. Each Minecraft target provides its own copy because the Fabric package
 * that owns these calls differs between versions; the shared code only calls these methods.
 */
public class KeyMappings {
    /**
     * Registers a key mapping so it appears in the controls screen and can be rebound.
     *
     * @param keyMapping the key mapping to register
     * @return the registered key mapping
     */
    public static KeyMapping register(KeyMapping keyMapping) {
        return KeyBindingHelper.registerKeyBinding(keyMapping);
    }

    /**
     * Returns the key or mouse button that a key mapping is currently bound to.
     *
     * @param keyMapping the key mapping to read
     * @return the bound key, which is unbound when the mapping has no key
     */
    public static InputConstants.Key boundKey(KeyMapping keyMapping) {
        return KeyBindingHelper.getBoundKeyOf(keyMapping);
    }
}
