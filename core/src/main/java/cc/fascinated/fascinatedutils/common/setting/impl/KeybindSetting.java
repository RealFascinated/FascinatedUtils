package cc.fascinated.fascinatedutils.common.setting.impl;

import cc.fascinated.fascinatedutils.platform.input.binding.BindingHandle;
import cc.fascinated.fascinatedutils.platform.input.binding.InputBinding;
import cc.fascinated.fascinatedutils.common.setting.Setting;

import java.util.Objects;

public class KeybindSetting extends Setting<String> {
    private final BindingHandle binding;

    public KeybindSetting(String id, BindingHandle binding) {
        this(builder().id(id).defaultValue("").binding(binding));
    }

    private KeybindSetting(Builder builder) {
        super(builder);
        binding = Objects.requireNonNull(builder.binding, "key binding is required");
    }

    public static Builder builder() {
        return new Builder();
    }

    public String currentBindingLabel() {
        return binding.label();
    }

    @Override
    public boolean isAtDefault() {
        return binding.isDefault();
    }

    public void applyBinding(InputBinding nextKey) {
        if (nextKey == null) {
            return;
        }
        binding.bind(nextKey);
    }

    /**
     * Restores the backing input binding to its registration default and clears the shadow string value.
     */
    @Override
    public void resetToDefault() {
        binding.reset();
        super.resetToDefault();
    }

    public static class Builder extends Setting.Builder<String, Builder> {
        private BindingHandle binding;

        public Builder binding(BindingHandle binding) {
            this.binding = binding;
            return this;
        }

        @Override
        public KeybindSetting build() {
            return new KeybindSetting(this);
        }

        @Override
        protected Builder self() {
            return this;
        }
    }
}
