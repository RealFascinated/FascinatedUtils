package cc.fascinated.fascinatedutils.common.setting.impl;

import cc.fascinated.fascinatedutils.common.util.NumberUtils;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Getter
public class SliderSetting extends Setting<Number> {
    private final float min;
    private final float max;
    private final float step;
    private @Nullable Function<Number, String> valueFormatter;

    private SliderSetting(SliderSetting.Builder builder) {
        super(builder);
        this.min = builder.minValue;
        this.max = builder.maxValue;
        this.step = builder.step;
        this.valueFormatter = builder.valueFormatter;
        setValue(getValue());
    }

    public static SliderSetting.Builder builder() {
        return new SliderSetting.Builder();
    }

    /**
     * Snaps a scalar to the nearest {@code step} increment within {@code min} and {@code max}.
     */
    public static float snapValue(float rawValue, float min, float max, float step) {
        if (step <= 0f || Float.isNaN(step)) {
            return limitSliderValue(rawValue, min, max);
        }
        float stepIndex = (rawValue - min) / step;
        float snapped = min + Math.round(stepIndex) * step;
        if (snapped < min) {
            snapped = min;
        }
        if (snapped > max) {
            snapped = max;
        }
        return snapped;
    }

    private static float limitSliderValue(float value, float min, float max) {
        if (Float.isNaN(max) || Float.compare(min, max) > 0) {
            return value < min ? min : Math.min(value, max);
        }
        return Math.clamp(value, min, max);
    }

    /**
     * Human-readable string for the slider value in settings UI; uses {@link #valueFormatter} when set, otherwise
     * {@link NumberUtils#formatCompactByStep(float, float)} with a multiplier suffix.
     */
    public String formatValueForDisplay() {
        return formatValueForDisplay(getValue());
    }

    /**
     * Human-readable string for an arbitrary slider value, so callers can measure what the slider may display without
     * changing the current value.
     *
     * @param value the value to format
     * @return the display string for the value
     */
    public String formatValueForDisplay(Number value) {
        if (valueFormatter != null) {
            return valueFormatter.apply(value);
        }
        return NumberUtils.formatCompactByStep(value.floatValue(), step) + "×";
    }

    /**
     * Lists every value the slider can hold, in step order, so the widest display string can be found up front.
     *
     * @return each snapped value from {@link #min} to {@link #max}, or just the two bounds when there is no step
     */
    public List<Float> possibleValues() {
        if (step <= 0f || Float.isNaN(step)) {
            return List.of(min, max);
        }
        int stepCount = Math.round((max - min) / step);
        List<Float> values = new ArrayList<>(stepCount + 1);
        for (int stepIndex = 0; stepIndex <= stepCount; stepIndex++) {
            values.add(snapValue(min + stepIndex * step, min, max, step));
        }
        return values;
    }

    /**
     * Assigns a slider value snapped to {@link #step} and clamped between {@link #min} and {@link #max}.
     * {@code null} resets to the snapped default.
     */
    @Override
    public void setValue(Number value) {
        if (value == null) {
            super.setValue(snapValue(getDefaultValue().floatValue(), min, max, step));
            return;
        }
        super.setValue(snapValue(limitSliderValue(value.floatValue(), min, max), min, max, step));
    }

    /**
     * Compares the snapped default, because the stored value is always snapped to {@link #step}. Comparing the raw
     * default would report a whole-number default as changed.
     *
     * @return true when the value equals the default after snapping
     */
    @Override
    public boolean isDefault() {
        return getValue().floatValue() == snapValue(getDefaultValue().floatValue(), min, max, step);
    }

    @Override
    public @Nullable JsonElement serializeValue() {
        return new JsonPrimitive(getValue());
    }

    @Override
    public boolean deserializeValue(@Nullable JsonElement json) {
        if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
            setValue(json.getAsFloat());
            return true;
        }
        return false;
    }

    public static class Builder extends Setting.Builder<Number, SliderSetting.Builder> {
        private float minValue;
        private float maxValue;
        private float step = 1f;
        private @Nullable Function<Number, String> valueFormatter;

        public SliderSetting.Builder minValue(float minValue) {
            this.minValue = minValue;
            return this;
        }

        public SliderSetting.Builder maxValue(float maxValue) {
            this.maxValue = maxValue;
            return this;
        }

        public SliderSetting.Builder step(float step) {
            this.step = step;
            return this;
        }

        public SliderSetting.Builder valueFormatter(@Nullable Function<Number, String> valueFormatter) {
            this.valueFormatter = valueFormatter;
            return this;
        }

        @Override
        public SliderSetting build() {
            return new SliderSetting(this);
        }

        @Override
        protected SliderSetting.Builder self() {
            return this;
        }
    }
}
