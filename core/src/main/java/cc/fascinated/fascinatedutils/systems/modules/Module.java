package cc.fascinated.fascinatedutils.systems.modules;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.SettingCategory;
import cc.fascinated.fascinatedutils.common.setting.SettingCategoryGrouper;
import cc.fascinated.fascinatedutils.systems.config.ConfigVersion;
import cc.fascinated.fascinatedutils.systems.config.io.GsonSerializable;
import cc.fascinated.fascinatedutils.systems.config.io.SettingsJsonCodec;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleRestriction;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Getter
public abstract class Module implements GsonSerializable<Module> {
    public static final String APPEARANCE_CATEGORY_DISPLAY_KEY = "alumite.setting.category.appearance";

    private final Translator translator;
    private final ModuleId moduleId;
    private final ModUiTextures icon;

    @Getter(AccessLevel.NONE)
    private String searchableText;
    @Getter(AccessLevel.NONE)
    private int searchableGeneration;

    /**
     * Whether this module, one of its settings or one of its setting sections matches a search query. The searchable
     * text is built lazily and rebuilt whenever the active language changes.
     *
     * @param queryLower the lowercased query
     * @return true when the query is empty or found in the module's searchable text
     */
    public boolean matchesSearch(String queryLower) {
        int generation = translator.generation();
        if (searchableText == null || searchableGeneration != generation) {
            StringBuilder text = new StringBuilder(getDisplayName().toLowerCase(Locale.ROOT));
            for (Setting<?> setting : settings) {
                text.append('\n').append(setting.searchableText(translator));
            }
            for (SettingCategory settingCategory : getSettingCategories()) {
                if (settingCategory.displayNameKey() != null && !settingCategory.displayNameKey().isBlank()) {
                    text.append('\n').append(translator.translate(settingCategory.displayNameKey()).toLowerCase(Locale.ROOT));
                }
            }
            searchableText = text.toString();
            searchableGeneration = generation;
        }
        return searchableText.contains(queryLower);
    }

    /**
     * Returns the persisted key of this module, which settings and translation keys are built from.
     *
     * @return the key held by this module's {@link ModuleId}
     */
    public String getModuleKey() {
        return moduleId.getKey();
    }

    /**
     * Returns the module's name in the active language.
     *
     * @return the translated name
     */
    public String getDisplayName() {
        return translator.translate(translationKey("name"));
    }

    /**
     * Builds a translation key below this module's prefix.
     *
     * @param name key suffix, such as {@code hud.cps}
     * @return {@code alumite.module.<module key>.<name>}
     */
    public String translationKey(String name) {
        return "alumite.module." + getModuleKey() + "." + name;
    }

    private final List<Setting<?>> settings = new ArrayList<>();
    private final Map<String, Setting<?>> settingsByKey = new HashMap<>();
    private final ModuleCategory category;

    private final boolean defaultEnabled;

    @Setter
    private boolean enabled;
    private long lastUsedMillis;
    private final List<ModuleRestriction> restrictions = new ArrayList<>();

    /**
     * Creates a module with an explicit persisted id.
     *
     * @param translator the active translations for the UI
     * @param moduleId the module's id; its key is what settings are stored under, so it must stay stable across releases
     * @param icon the icon shown for the module in the UI
     * @param category the category the module is listed under
     * @param defaultEnabled whether the module is enabled before any saved state is loaded
     */
    public Module(Translator translator, ModuleId moduleId, ModUiTextures icon, ModuleCategory category, boolean defaultEnabled) {
        this.translator = translator;
        this.moduleId = moduleId;
        this.icon = icon;
        this.category = category;
        this.defaultEnabled = defaultEnabled;
        this.enabled = defaultEnabled;
    }

    /**
     * Creates a disabled-by-default module with an explicit persisted id.
     *
     * @param translator the active translations for the UI
     * @param moduleId the module's id; its key must stay stable across releases
     * @param icon the icon shown for the module in the UI
     * @param category the category the module is listed under
     */
    public Module(Translator translator, ModuleId moduleId, ModUiTextures icon, ModuleCategory category) {
        this(translator, moduleId, icon, category, false);
    }

    /**
     * Returns the config version of this module.
     * Reads the {@link ConfigVersion} annotation on the concrete class; defaults to {@code 1} if absent.
     *
     * @return the module config version
     */
    public int getVersion() {
        ConfigVersion annotation = getClass().getAnnotation(ConfigVersion.class);
        return annotation != null ? annotation.value() : 1;
    }

    /**
     * Registers a setting for this module. Use {@code getCategoryDisplayKey()} on {@link Setting the setting} for a section
     * header in the module settings UI; omit or blank the key for top-level rows before categorized sections.
     *
     * @param setting the setting definition to append
     */
    public void addSetting(Setting<?> setting) {
        applyTranslationPrefix(setting);
        this.settings.add(setting);
        this.settingsByKey.putIfAbsent(setting.getSettingKey(), setting);
    }

    private void applyTranslationPrefix(Setting<?> setting) {
        setting.setTranslationKeyPrefix("alumite.module." + getModuleKey());
        for (Setting<?> sub : setting.getSubSettings()) {
            applyTranslationPrefix(sub);
        }
    }

    /**
     * Lists every setting on this module in registration order (suitable for persistence).
     *
     * @return an unmodifiable view of all settings
     */
    public List<Setting<?>> getAllSettings() {
        return List.copyOf(settings);
    }

    /**
     * Top-level settings: those with no {@code getCategoryDisplayKey()} value (or a blank key) on {@link Setting}, in registration order.
     *
     * @return an unmodifiable list of those settings
     */
    public List<Setting<?>> getSettings() {
        return SettingCategoryGrouper.topLevelInRegistrationOrder(settings);
    }

    /**
     * Setting categories derived from non-blank {@code getCategoryDisplayKey()} values on each {@link Setting}.
     *
     * @return an unmodifiable list of categories
     */
    public List<SettingCategory> getSettingCategories() {
        return SettingCategoryGrouper.categoriesInRegistrationOrder(settings);
    }

    /**
     * Looks up a setting by runtime type and setting key.
     *
     * @param settingType expected concrete setting class
     * @param settingId   persisted setting key
     * @param <S>         setting implementation type
     * @return the matching setting, or empty when not found
     */
    @SuppressWarnings("unchecked")
    public <S extends Setting<?>> Optional<S> getSetting(Class<S> settingType, String settingId) {
        Setting<?> setting = settingsByKey.get(settingId);
        if (setting != null && settingType.isInstance(setting)) {
            return Optional.of((S) setting);
        }
        return Optional.empty();
    }

    /**
     * Registers a condition that keeps this module off, and explains why, while it holds.
     *
     * @param restriction the restriction to apply
     */
    protected void addRestriction(ModuleRestriction restriction) {
        restrictions.add(restriction);
    }

    /**
     * Finds the first restriction that currently keeps this module off.
     *
     * @return the violated restriction, or empty when the module is free to run
     */
    public Optional<ModuleRestriction> getActiveRestriction() {
        return Optional.ofNullable(findActiveRestriction());
    }

    /**
     * Allocation-free variant of {@link #getActiveRestriction()} for per-frame callers.
     *
     * @return the violated restriction, or {@code null} when the module is free to run
     */
    public @Nullable ModuleRestriction findActiveRestriction() {
        for (int index = 0; index < restrictions.size(); index++) {
            ModuleRestriction restriction = restrictions.get(index);
            if (restriction.isViolated()) {
                return restriction;
            }
        }
        return null;
    }

    /**
     * Whether this module is hidden from the settings screen, because a restriction that hides it is violated.
     *
     * @return true when hidden
     */
    public boolean isHidden() {
        for (int index = 0; index < restrictions.size(); index++) {
            ModuleRestriction restriction = restrictions.get(index);
            if (restriction.isHidesModule() && restriction.isViolated()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the module is switched on and no restriction holds it off.
     *
     * @return true when running
     */
    public boolean isEnabled() {
        return enabled && findActiveRestriction() == null;
    }

    /**
     * Whether the user switched this module on, ignoring restrictions.
     *
     * @return the stored enabled state
     */
    public boolean isUserEnabled() {
        return enabled;
    }

    /**
     * Records that the user just toggled or opened this module in the settings screen.
     */
    public void markUsed() {
        lastUsedMillis = System.currentTimeMillis();
    }

    public void resetToDefault() {
        setEnabled(defaultEnabled);
        for (Setting<?> setting : settings) {
            if (!setting.isPersisted() || setting.isBound()) {
                continue;
            }
            setting.resetToDefault();
        }
    }

    /**
     * Hook for upgrading stored data written by an older module version. Runs before settings are loaded.
     *
     * @param storedVersion the version recorded with the stored data
     * @param data          the stored module JSON, which may be modified in place
     */
    protected void migrate(int storedVersion, JsonObject data) {
    }

    @Override
    public JsonElement serialize(Gson gson) {
        JsonObject root = new JsonObject();
        root.addProperty("enabled", enabled);
        root.addProperty("lastUsed", lastUsedMillis);
        root.add("settings", SettingsJsonCodec.INSTANCE.serialize(settings, gson));
        return root;
    }

    @Override
    public Module deserialize(JsonElement data, Gson gson) {
        if (!data.isJsonObject()) {
            return this;
        }
        JsonObject root = data.getAsJsonObject();
        int storedVersion = root.has("version") && root.get("version").isJsonPrimitive() ? root.get("version").getAsInt() : 1;
        migrate(storedVersion, root);
        if (root.has("enabled")) {
            JsonElement enabledEl = root.get("enabled");
            if (enabledEl.isJsonPrimitive()) {
                setEnabled(enabledEl.getAsBoolean());
            }
        }
        // A timestamp that is not a number is skipped, so it cannot stop the settings below from loading.
        if (root.has("lastUsed") && root.get("lastUsed").isJsonPrimitive() && root.get("lastUsed").getAsJsonPrimitive().isNumber()) {
            lastUsedMillis = root.get("lastUsed").getAsLong();
        }
        JsonObject settingsJson = root.has("settings") && root.get("settings").isJsonObject() ? root.get("settings").getAsJsonObject() : new JsonObject();
        SettingsJsonCodec.INSTANCE.deserialize(settingsJson, settings, gson, "module " + getModuleKey());
        return this;
    }
}
