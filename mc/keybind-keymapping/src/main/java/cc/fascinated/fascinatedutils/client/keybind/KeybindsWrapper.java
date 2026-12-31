package cc.fascinated.fascinatedutils.client.keybind;

import cc.fascinated.fascinatedutils.platform.input.binding.BindingHandle;
import cc.fascinated.fascinatedutils.platform.input.binding.InputBinding;
import cc.fascinated.fascinatedutils.platform.input.binding.Keybinds;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

public class KeybindsWrapper implements Keybinds {
    private static final Logger LOGGER = LoggerFactory.getLogger(KeybindsWrapper.class);
    public static final KeybindsWrapper INSTANCE = new KeybindsWrapper();
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, BuildInfo.MOD_ID));

    private final Map<KeyMapping, Runnable> keybindCallbacks = new LinkedHashMap<>();

    /**
     * Dispatches every registered callback whose key was pressed this tick. Intended to run once per client tick from Fabric.
     */
    public static void dispatchRegisteredCallbacks() {
        for (Map.Entry<KeyMapping, Runnable> entry : INSTANCE.keybindCallbacks.entrySet()) {
            try {
                if (entry.getKey().consumeClick()) {
                    entry.getValue().run();
                }
            } catch (Throwable throwable) {
                LOGGER.error("Keybind callback failed for {}", entry.getKey().getName(), throwable);
            }
        }
    }

    @Override
    public BindingHandle register(String translationKey, String defaultName, Runnable callback) {
        KeyMapping keyMapping = registerMapping(translationKey, defaultName);
        keybindCallbacks.put(keyMapping, callback);
        return new MinecraftBindingHandle(keyMapping);
    }

    @Override
    public BindingHandle register(String translationKey, String defaultName) {
        return new MinecraftBindingHandle(registerMapping(translationKey, defaultName));
    }

    private KeyMapping registerMapping(String translationKey, String defaultName) {
        InputConstants.Key defaultKey = InputConstants.getKey(defaultName);
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(translationKey, defaultKey.getType(), defaultKey.getValue(), CATEGORY));
    }

    private record MinecraftBindingHandle(KeyMapping mapping) implements BindingHandle {
        @Override
        public boolean isDown() {
            return mapping.isDown();
        }

        @Override
        public void bind(InputBinding binding) {
            apply(InputConstants.getKey(binding.name()));
        }

        @Override
        public String label() {
            return mapping.getTranslatedKeyMessage().getString();
        }

        @Override
        public boolean isDefault() {
            return mapping.isDefault();
        }

        @Override
        public void reset() {
            apply(mapping.getDefaultKey());
        }

        private void apply(InputConstants.Key key) {
            mapping.setKey(key);
            KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        }
    }
}
