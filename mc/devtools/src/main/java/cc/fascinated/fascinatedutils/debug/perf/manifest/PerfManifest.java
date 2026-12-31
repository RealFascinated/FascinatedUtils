package cc.fascinated.fascinatedutils.debug.perf.manifest;

import cc.fascinated.fascinatedutils.client.keybind.KeybindsWrapper;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.SettingCategory;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.platform.capability.Capability;
import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import meteordevelopment.orbit.EventBus;
import meteordevelopment.orbit.listeners.IListener;
import meteordevelopment.orbit.listeners.LambdaListener;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Writes what the mod's registries hold at the title screen as sorted JSON: modules and their settings, HUD panel ids,
 * keybind names, command roots, event-bus subscribers, capability flags, mixin config entries and translation keys that
 * do not resolve. Two runs of the same checkout and target write the same file, so diffing a capture from before a
 * change against one from after shows any drift in those registries.
 *
 * <p>Settings are written with their defaults, not the saved values, so the run's config folder does not change the
 * output. Mixin entries are written by simple class name, so moving a mixin between packages does not change the diff.
 */
public class PerfManifest {
    /**
     * The shared instance the perf harness writes through, set by the constructor.
     */
    public static PerfManifest INSTANCE;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String DEVTOOLS_MOD_ID = "alumite-devtools";
    private static final List<String> ALUMITE_MOD_IDS = List.of(BuildInfo.MOD_ID, DEVTOOLS_MOD_ID);
    private static final String FABRIC_MOD_JSON = "fabric.mod.json";
    private static final String MIXINS_KEY = "mixins";
    private static final List<String> MIXIN_SECTIONS = List.of("client", "mixins", "server");

    private final Translator translator;
    private final PlatformCapabilities capabilities;

    /**
     * Creates the manifest writer and makes it the shared instance.
     *
     * @param translator   the active translations, used to find keys that do not resolve
     * @param capabilities the platform capabilities of the running game version
     */
    public PerfManifest(Translator translator, PlatformCapabilities capabilities) {
        this.translator = translator;
        this.capabilities = capabilities;
        INSTANCE = this;
    }

    /**
     * Builds the manifest and writes it as pretty JSON, creating the parent folders when they are missing.
     *
     * @param file the file to write
     * @throws IOException when the file cannot be written or a loaded mixin config cannot be read
     */
    public void write(Path file) throws IOException {
        Set<String> unresolvedKeys = new TreeSet<>();
        Map<String, Object> manifest = new TreeMap<>();
        manifest.put("capabilities", capabilitySection(unresolvedKeys));
        manifest.put("commands", commandRoots());
        manifest.put("eventSubscribers", eventSubscribers());
        manifest.put("hudPanels", hudPanelIds());
        manifest.put("keybinds", keybindNames());
        manifest.put("mixins", mixinSimpleNames());
        manifest.put("modules", moduleSection(unresolvedKeys));
        manifest.put("translationKeysUnresolved", unresolvedKeys);

        Path absoluteFile = file.toAbsolutePath();
        if (absoluteFile.getParent() != null) {
            Files.createDirectories(absoluteFile.getParent());
        }
        Files.writeString(absoluteFile, GSON.toJson(manifest) + "\n", StandardCharsets.UTF_8);
    }

    private Map<String, Object> capabilitySection(Set<String> unresolvedKeys) {
        Map<String, Object> section = new TreeMap<>();
        for (Capability capability : Capability.values()) {
            Map<String, Object> entry = new TreeMap<>();
            Optional<String> unavailableReason = capabilities.unavailableReason(capability);
            entry.put("supported", unavailableReason.isEmpty());
            unavailableReason.ifPresent(reasonKey -> {
                entry.put("unavailableReason", reasonKey);
                markIfUnresolved(reasonKey, unresolvedKeys);
            });
            section.put(capability.name(), entry);
        }
        return section;
    }

    private Map<String, Object> moduleSection(Set<String> unresolvedKeys) {
        Map<String, Object> modules = new TreeMap<>();
        for (Module module : ModuleRegistry.INSTANCE.getModules()) {
            Map<String, Object> entry = new TreeMap<>();
            entry.put("category", String.valueOf(module.getCategory()));
            entry.put("defaultEnabled", module.isDefaultEnabled());
            Map<String, Object> settings = new TreeMap<>();
            addSettings(settings, "", module.getAllSettings(), unresolvedKeys);
            entry.put("settings", settings);
            markIfUnresolved("alumite.module." + module.getModuleKey() + ".name", unresolvedKeys);
            for (SettingCategory settingCategory : module.getSettingCategories()) {
                String displayNameKey = settingCategory.displayNameKey();
                if (displayNameKey != null && !displayNameKey.isBlank()) {
                    markIfUnresolved(displayNameKey, unresolvedKeys);
                }
            }
            modules.put(module.getModuleKey(), entry);
        }
        return modules;
    }

    /**
     * Adds settings and their sub-settings, keyed by a path such as {@code parent/child} so sub-settings stay unique.
     */
    private void addSettings(Map<String, Object> out, String parentPath, List<Setting<?>> settings, Set<String> unresolvedKeys) {
        for (Setting<?> setting : settings) {
            String path = parentPath.isEmpty() ? setting.getSettingKey() : parentPath + "/" + setting.getSettingKey();
            out.put(path, describeSetting(setting));
            if (setting.getNameProvider() == null) {
                markIfUnresolved(setting.getTranslationKeyPrefix() + "." + setting.getSettingKey() + ".display_name", unresolvedKeys);
            }
            addSettings(out, path, setting.getSubSettings(), unresolvedKeys);
        }
    }

    private Map<String, Object> describeSetting(Setting<?> setting) {
        Map<String, Object> entry = new TreeMap<>();
        Object defaultValue = setting.getDefaultValue();
        entry.put("type", setting.getClass().getSimpleName());
        entry.put("default", describeValue(defaultValue));
        if (setting.getCategoryDisplayKey() != null) {
            entry.put("category", setting.getCategoryDisplayKey());
        }
        if (setting instanceof SliderSetting slider) {
            Map<String, Object> range = new TreeMap<>();
            range.put("min", slider.getMin());
            range.put("max", slider.getMax());
            range.put("step", slider.getStep());
            entry.put("range", range);
        }
        if (defaultValue instanceof Enum<?> enumDefault) {
            List<String> constants = new ArrayList<>();
            for (Object constant : enumDefault.getDeclaringClass().getEnumConstants()) {
                constants.add(((Enum<?>) constant).name());
            }
            entry.put("enum", constants);
        }
        return entry;
    }

    private Object describeValue(Object value) {
        if (value instanceof SettingColor color) {
            return String.format(Locale.ROOT, "rgba(%d,%d,%d,%d) rainbow=%b", color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha(), color.isRainbow());
        }
        if (value instanceof Enum<?> enumValue) {
            return enumValue.name();
        }
        return value;
    }

    private Set<String> hudPanelIds() {
        Set<String> ids = new TreeSet<>();
        for (HudPanel hudPanel : ModuleRegistry.INSTANCE.getHudPanels()) {
            ids.add(hudPanel.getId());
        }
        return ids;
    }

    private Set<String> keybindNames() {
        Set<String> names = new TreeSet<>();
        for (KeyMapping keyMapping : Minecraft.getInstance().options.keyMappings) {
            if (keyMapping.getCategory() == KeybindsWrapper.CATEGORY) {
                names.add(keyMapping.getName());
            }
        }
        return names;
    }

    /**
     * Lists the command roots the client command registration callbacks add. Fabric only builds the live dispatcher when a
     * world is joined, so this runs the callbacks against a scratch dispatcher. The registry access is passed as null:
     * the mod's own command registration only adds literals and does not read it.
     *
     * @return the sorted root command names
     */
    private Set<String> commandRoots() {
        CommandDispatcher<FabricClientCommandSource> scratchDispatcher = new CommandDispatcher<>();
        ClientCommandRegistrationCallback.EVENT.invoker().register(scratchDispatcher, null);
        Set<String> roots = new TreeSet<>();
        for (CommandNode<FabricClientCommandSource> root : scratchDispatcher.getRoot().getChildren()) {
            roots.add(root.getName());
        }
        return roots;
    }

    /**
     * Reads the event bus's listener table, which Orbit keeps private, and maps each event type to the classes that
     * subscribed to it.
     */
    @SuppressWarnings("unchecked")
    private Map<String, Set<String>> eventSubscribers() {
        Map<String, Set<String>> subscribers = new TreeMap<>();
        try {
            Field busField = FascinatedEventBus.class.getDeclaredField("bus");
            busField.setAccessible(true);
            EventBus bus = (EventBus) busField.get(FascinatedEventBus.INSTANCE);
            Field listenerMapField = EventBus.class.getDeclaredField("listenerMap");
            listenerMapField.setAccessible(true);
            Map<Class<?>, IListener[]> listenerMap = (Map<Class<?>, IListener[]>) listenerMapField.get(bus);
            for (Map.Entry<Class<?>, IListener[]> entry : listenerMap.entrySet()) {
                for (IListener listener : entry.getValue()) {
                    if (!(listener instanceof LambdaListener lambdaListener)) {
                        throw new IllegalStateException("unknown listener type " + listener.getClass().getName());
                    }
                    subscribers.computeIfAbsent(entry.getKey().getSimpleName(), key -> new TreeSet<>()).add(lambdaListener.getTarget().getSimpleName());
                }
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("could not read the event bus listeners", exception);
        }
        return subscribers;
    }

    /**
     * Lists the simple names of every mixin class in the mod's mixin configs. The configs come from the {@code mixins}
     * list of each Alumite mod's {@code fabric.mod.json}, the list Fabric registers them from. Simple names keep an entry
     * stable when its mixin moves to another package.
     *
     * @return the sorted simple class names
     * @throws IOException when a manifest or a config cannot be read
     */
    private Set<String> mixinSimpleNames() throws IOException {
        Set<String> simpleNames = new TreeSet<>();
        for (String modId : ALUMITE_MOD_IDS) {
            ModContainer container = FabricLoader.getInstance().getModContainer(modId).orElseThrow();
            Path modJson = container.findPath(FABRIC_MOD_JSON).orElseThrow(() -> new IOException(modId + " has no " + FABRIC_MOD_JSON));
            // The built fabric.mod.json starts with a byte order mark, which the JSON parser rejects.
            String modMetadataText = Files.readString(modJson, StandardCharsets.UTF_8).replace("\uFEFF", "");
            JsonObject modMetadata = JsonParser.parseString(modMetadataText).getAsJsonObject();
            if (!modMetadata.has(MIXINS_KEY)) {
                continue;
            }
            for (JsonElement configName : modMetadata.getAsJsonArray(MIXINS_KEY)) {
                readMixinConfig(configName.getAsString(), simpleNames);
            }
        }
        return simpleNames;
    }

    private void readMixinConfig(String configName, Set<String> simpleNames) throws IOException {
        try (InputStream stream = PerfManifest.class.getClassLoader().getResourceAsStream(configName)) {
            if (stream == null) {
                throw new IOException("mixin config " + configName + " is not on the classpath");
            }
            JsonObject config = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String section : MIXIN_SECTIONS) {
                if (!config.has(section)) {
                    continue;
                }
                for (JsonElement element : config.getAsJsonArray(section)) {
                    String entry = element.getAsString();
                    simpleNames.add(entry.substring(entry.lastIndexOf('.') + 1));
                }
            }
        }
    }

    private void markIfUnresolved(String translationKey, Set<String> unresolvedKeys) {
        if (!translator.has(translationKey)) {
            unresolvedKeys.add(translationKey);
        }
    }
}
