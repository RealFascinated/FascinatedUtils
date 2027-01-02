package cc.fascinated.fascinatedutils.common.setting.impl;

import cc.fascinated.fascinatedutils.common.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public class EnumSetting<T extends Enum<T>> extends Setting<T> {

    private final Class<T> enumType;
    private @Nullable Function<T, String> valueFormatter;
    private final boolean dropdown;

    private EnumSetting(Builder<T> builder) {
        super(builder);
        this.enumType = builder.enumType != null ? builder.enumType : inferEnumType(getDefaultValue());
        this.valueFormatter = builder.valueFormatter;
        this.dropdown = builder.dropdown;
    }

    public static <E extends Enum<E>> Builder<E> builder() {
        return new Builder<>();
    }

    private static <T extends Enum<T>> Class<T> inferEnumType(T defaultEnumValue) {
        return defaultEnumValue.getDeclaringClass();
    }

    /**
     * Whether the settings screen shows this setting as a dropdown list instead of a cycle button.
     *
     * @return true when the setting opens a dropdown list
     */
    public boolean isDropdown() {
        return dropdown;
    }

    /**
     * The constants this setting can take, in declaration order.
     *
     * @return the immutable list of every constant of the enum
     */
    public List<T> getConstants() {
        return List.of(enumType.getEnumConstants());
    }

    /**
     * Formats the enum name for the UI to use.
     *
     * @param value the value to format
     * @return the formatted value
     */
    public String formatValueForDisplay(T value) {
        if (valueFormatter != null) {
            return valueFormatter.apply(value);
        }
        return formatEnumName(value);
    }

    /**
     * Formats the current enum name for the UI to use.
     *
     * @return the formatted value
     */
    public String formatValueForDisplay() {
        return formatValueForDisplay(getValue());
    }

    /**
     * Title-case words split on underscores, used when no value formatter is set.
     *
     * @param choice the constant to format, or null
     * @return the formatted name, or an empty string for null
     */
    private static String formatEnumName(Enum<?> choice) {
        if (choice == null) {
            return "";
        }
        String[] parts = choice.name().split("_");
        StringBuilder builder = new StringBuilder();
        for (int partIndex = 0; partIndex < parts.length; partIndex++) {
            if (partIndex > 0) {
                builder.append(' ');
            }
            String part = parts[partIndex];
            if (part.isEmpty()) {
                continue;
            }
            builder.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                builder.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return builder.toString();
    }

    /**
     * Advance the {@code getValue()} result to the next enum constant in declaration order (wraps after the last).
     */
    public void cycleNextConstant() {
        T[] constants = enumType.getEnumConstants();
        int nextOrdinal = (getValue().ordinal() + 1) % constants.length;
        setValue(constants[nextOrdinal]);
    }

    /**
     * Set the value from a persisted enum constant name. An unknown name leaves the value untouched.
     *
     * @param name {@link Enum#name()} of the desired constant
     * @return true when the name matches a constant, false otherwise
     */
    public boolean setFromPersistentName(String name) {
        try {
            setValue(Enum.valueOf(enumType, name));
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    @Override
    public @Nullable JsonElement serializeValue() {
        return new JsonPrimitive(getValue().name());
    }

    @Override
    public boolean deserializeValue(@Nullable JsonElement json) {
        return json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isString() && setFromPersistentName(json.getAsString());
    }

    public static class Builder<T extends Enum<T>> extends Setting.Builder<T, Builder<T>> {
        private @Nullable Class<T> enumType;
        private @Nullable Function<T, String> valueFormatter;
        private boolean dropdown;

        public Builder<T> enumType(Class<T> enumType) {
            this.enumType = enumType;
            return this;
        }

        public Builder<T> valueFormatter(@Nullable Function<T, String> valueFormatter) {
            this.valueFormatter = valueFormatter;
            return this;
        }

        /**
         * Shows the setting as a dropdown list on the settings screen instead of a cycle button.
         *
         * @param dropdown true to open a dropdown list when the setting is clicked
         * @return this builder
         */
        public Builder<T> dropdown(boolean dropdown) {
            this.dropdown = dropdown;
            return this;
        }

        @Override
        public EnumSetting<T> build() {
            return new EnumSetting<>(this);
        }

        @Override
        protected Builder<T> self() {
            return this;
        }
    }
}
