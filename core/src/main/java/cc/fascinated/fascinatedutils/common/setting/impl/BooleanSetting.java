package cc.fascinated.fascinatedutils.common.setting.impl;

import cc.fascinated.fascinatedutils.common.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class BooleanSetting extends Setting<Boolean> {
    private BooleanSetting(Builder builder) {
        super(builder);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * Whether this toggle is currently on ({@code true}).
     */
    public boolean isEnabled() {
        return Boolean.TRUE.equals(getValue());
    }

    /**
     * Whether this toggle is currently off ({@code false}) or unset.
     */
    public boolean isDisabled() {
        return !isEnabled();
    }

    /**
     * A disabled toggle hides its sub-settings, so they get no rows and are not searched.
     *
     * @return the sub-settings shown while this toggle is on, otherwise none
     */
    @Override
    public List<Setting<?>> getVisibleSubSettings() {
        if (isDisabled()) {
            return List.of();
        }
        return super.getVisibleSubSettings();
    }

    @Override
    public @Nullable JsonElement serializeValue() {
        return new JsonPrimitive(getValue());
    }

    @Override
    public boolean deserializeValue(@Nullable JsonElement json) {
        if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isBoolean()) {
            setValue(json.getAsBoolean());
            return true;
        }
        return false;
    }

    public static class Builder extends Setting.Builder<Boolean, Builder> {
        @Override
        public BooleanSetting build() {
            return new BooleanSetting(this);
        }

        @Override
        protected Builder self() {
            return this;
        }
    }
}
