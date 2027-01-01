package cc.fascinated.fascinatedutils.common.setting;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.config.io.GsonSerializable;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Getter
@Setter
public class Setting<T> implements GsonSerializable<Setting<T>> {
    private final String settingKey;
    private final T defaultValue;
    private final @Nullable String categoryDisplayKey;
    private final @Nullable Supplier<Boolean> locked;
    private final @Nullable Supplier<T> boundGetter;
    private final @Nullable Consumer<T> boundSetter;
    private final @Nullable Supplier<String> nameProvider;
    private final @Nullable Supplier<@Nullable String> tooltipProvider;
    private final List<Setting<?>> subSettings = new ArrayList<>();
    private String translationKeyPrefix = "alumite.setting";
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private T value;
    /**
     * The stored JSON this setting could not accept, written back on save until the user changes the value.
     */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private @Nullable JsonElement rejectedValue;
    private boolean subSetting;

    protected Setting(Builder<T, ?> builder) {
        this.settingKey = Objects.requireNonNull(builder.id, "setting id is required");
        this.defaultValue = Objects.requireNonNull(builder.defaultValue, "default value is required");
        this.value = this.defaultValue;
        this.boundGetter = builder.boundGetter;
        this.boundSetter = builder.boundSetter;
        this.categoryDisplayKey = builder.categoryDisplayKey;
        this.locked = builder.locked;
        this.nameProvider = builder.nameProvider;
        this.tooltipProvider = builder.tooltipProvider;
    }

    private String resolveTranslatedDisplayName(Translator translator) {
        String keyBase = translationKeyPrefix + "." + settingKey;
        return translator.translate(keyBase + ".display_name");
    }

    private @Nullable String resolveTranslatedTooltip(Translator translator) {
        String key = translationKeyPrefix + "." + settingKey + ".description";
        if (!translator.has(key)) {
            return null;
        }
        String translated = translator.translate(key);
        return translated.isBlank() ? null : translated;
    }

    /**
     * Whether this setting reads and writes an external value instead of holding its own.
     */
    public boolean isBound() {
        return boundGetter != null;
    }

    /**
     * Current value, read from the bound source when one is set.
     */
    public T getValue() {
        return boundGetter != null ? boundGetter.get() : value;
    }

    /**
     * Updates the value, writing through to the bound source when one is set.
     *
     * @param value the new value
     */
    public void setValue(T value) {
        rejectedValue = null;
        if (boundSetter != null) {
            boundSetter.accept(value);
            return;
        }
        this.value = value;
    }

    /**
     * Resolves the visible label for this setting.
     *
     * @param translator the active translations for the UI
     * @return the custom label or the translated default
     */
    public String getName(Translator translator) {
        return nameProvider == null ? resolveTranslatedDisplayName(translator) : nameProvider.get();
    }

    /**
     * Resolves the description for this setting when one is available.
     *
     * @param translator the active translations for the UI
     * @return the custom or translated description, or null when absent
     */
    public @Nullable String getTooltip(Translator translator) {
        return tooltipProvider == null ? resolveTranslatedTooltip(translator) : tooltipProvider.get();
    }

    /**
     * Text a settings search matches against: the display name and the tooltip, lowercased.
     *
     * @param translator the active translations for the UI
     * @return the lowercased searchable text of this setting
     */
    public String searchableText(Translator translator) {
        String tooltip = getTooltip(translator);
        String name = getName(translator);
        return (tooltip == null ? name : name + "\n" + tooltip).toLowerCase(Locale.ROOT);
    }

    /**
     * Whether this setting matches a search query.
     *
     * @param translator the active translations for the UI
     * @param queryLower the lowercased query
     * @return true when the name or tooltip contains the query
     */
    public boolean matchesSearch(Translator translator, String queryLower) {
        return searchableText(translator).contains(queryLower);
    }

    public void setTranslationKeyPrefix(String translationKeyPrefix) {
        this.translationKeyPrefix = Objects.requireNonNull(translationKeyPrefix, "translation key prefix is required");
    }

    public boolean isLocked() {
        return locked != null && Boolean.TRUE.equals(locked.get());
    }

    public void resetToDefault() {
        setValue(defaultValue);
    }

    /**
     * Whether the current value equals the registered default, so resetting would change nothing. Settings whose value
     * is not compared by equality override this.
     *
     * @return true when the current value is the default
     */
    public boolean isDefault() {
        return Objects.equals(getValue(), defaultValue);
    }

    /**
     * Resets the settings that a reset restores: persisted settings that are not bound to an external value. Keybinds
     * are skipped because the input system owns them, and bound settings because their source owns the value.
     *
     * @param settings the settings to reset, in any order; their sub-settings are reset too
     */
    public static void resetToDefaults(List<Setting<?>> settings) {
        for (Setting<?> setting : settings) {
            if (setting.isPersisted() && !setting.isBound()) {
                setting.resetToDefault();
            }
            resetToDefaults(setting.getSubSettings());
        }
    }

    public void addSubSetting(Setting<?> sub) {
        sub.subSetting = true;
        subSettings.add(sub);
    }

    public List<Setting<?>> getSubSettings() {
        return Collections.unmodifiableList(subSettings);
    }

    public boolean hasSubSettings() {
        return !subSettings.isEmpty();
    }

    /**
     * Sub-settings whose rows are shown under this setting, in registration order. Settings that hide their
     * sub-settings in some states override this.
     *
     * @return the sub-settings currently shown under this setting
     */
    public List<Setting<?>> getVisibleSubSettings() {
        return getSubSettings();
    }

    /**
     * Whether this setting is saved in Alumite's config and restored by a module reset. Keybinds are not, because
     * the input system owns their binding.
     *
     * @return true when the setting is saved and reset with its module
     */
    public boolean isPersisted() {
        return true;
    }

    public @Nullable JsonElement serializeValue() {
        return null;
    }

    /**
     * Applies a stored JSON value to this setting.
     *
     * @param json the stored value, possibly null
     * @return true when the value was accepted, false when its type or content is not usable here
     */
    public boolean deserializeValue(@Nullable JsonElement json) {
        return false;
    }

    /**
     * Whether the last stored value was rejected and is being kept for the next save.
     *
     * @return true when a rejected raw value is held
     */
    public boolean hasRejectedValue() {
        return rejectedValue != null;
    }

    /**
     * Writes the rejected raw value back unchanged while it is held, so data this build cannot read survives a save.
     *
     * @param gson the Gson instance used to serialise values
     * @return the held raw value, the current value, or JSON null for bound settings
     */
    @Override
    public JsonElement serialize(Gson gson) {
        if (isBound()) {
            return JsonNull.INSTANCE;
        }
        if (rejectedValue != null) {
            return rejectedValue.deepCopy();
        }
        JsonElement serialized = serializeValue();
        return serialized != null ? serialized : JsonNull.INSTANCE;
    }

    /**
     * Applies a stored value and keeps the raw JSON when this build rejects it.
     *
     * @param data the stored value
     * @param gson the Gson instance used to deserialise values
     * @return this setting
     */
    @Override
    public Setting<T> deserialize(JsonElement data, Gson gson) {
        if (isBound()) {
            return this;
        }
        rejectedValue = acceptsStoredValue(data) ? null : data.deepCopy();
        return this;
    }

    /**
     * Applies a stored value, treating a value that throws while it is applied the same as one this build rejects, so
     * the raw JSON is kept for the next save instead of being replaced by the default.
     *
     * @param data the stored value
     * @return true when the value was applied, false when it was rejected or could not be read
     */
    private boolean acceptsStoredValue(JsonElement data) {
        try {
            return deserializeValue(data);
        } catch (RuntimeException exception) {
            return false;
        }
    }

    public static abstract class Builder<T, B extends Builder<T, B>> {
        private String id;
        private T defaultValue;
        private @Nullable String categoryDisplayKey;
        private @Nullable Supplier<T> boundGetter;
        private @Nullable Consumer<T> boundSetter;
        private @Nullable Supplier<Boolean> locked;
        private @Nullable Supplier<String> nameProvider;
        private @Nullable Supplier<@Nullable String> tooltipProvider;

        public B id(String id) {
            this.id = id;
            return self();
        }

        public B defaultValue(T defaultValue) {
            this.defaultValue = defaultValue;
            return self();
        }

        /**
         * Backs the setting with an external value (such as a vanilla option). The source is the single
         * source of truth, so the setting is not persisted in Alumite's config.
         *
         * @param getter reads the current value
         * @param setter writes a new value
         * @return this builder
         */
        public B bind(Supplier<T> getter, Consumer<T> setter) {
            this.boundGetter = getter;
            this.boundSetter = setter;
            return self();
        }

        public B categoryDisplayKey(@Nullable String categoryDisplayKey) {
            this.categoryDisplayKey = categoryDisplayKey;
            return self();
        }

        public B locked(@Nullable Supplier<Boolean> locked) {
            this.locked = locked;
            return self();
        }

        public B displayName(Supplier<String> displayNameProvider) {
            this.nameProvider = displayNameProvider;
            return self();
        }

        public B displayName(String displayName) {
            this.nameProvider = () -> displayName;
            return self();
        }

        public B tooltip(Supplier<@Nullable String> tooltipProvider) {
            this.tooltipProvider = tooltipProvider;
            return self();
        }

        public abstract Setting<T> build();

        protected abstract B self();
    }
}