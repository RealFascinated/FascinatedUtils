package cc.fascinated.fascinatedutils.common.setting.impl;

import cc.fascinated.fascinatedutils.common.setting.Setting;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.Objects;
import java.util.function.Supplier;

public class KeybindSetting extends Setting<String> {
    private final KeyMapping keyMapping;

    public KeybindSetting(String id, Supplier<KeyMapping> keyBindingSupplier) {
        this(builder().id(id).defaultValue("").keyBindingSupplier(keyBindingSupplier));
    }

    private KeybindSetting(Builder builder) {
        super(builder);
        keyMapping = Objects.requireNonNull(builder.keyBindingSupplier.get(), "key binding supplier is required");
    }

    public static Builder builder() {
        return new Builder();
    }

    public String currentBindingLabel() {
        return this.keyMapping.getTranslatedKeyMessage().getString();
    }

    @Override
    public boolean isAtDefault() {
        return this.keyMapping.isDefault();
    }

    public void applyBinding(InputConstants.Key nextKey) {
        if (nextKey == null) {
            return;
        }
        this.keyMapping.setKey(nextKey);
        saveBinding();
    }

    /**
     * Restores the backing {@link KeyMapping} to its registration default and clears the shadow string value.
     */
    @Override
    public void resetToDefault() {
        this.keyMapping.setKey(this.keyMapping.getDefaultKey());
        saveBinding();
        super.resetToDefault();
    }

    private void saveBinding() {
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    public static class Builder extends Setting.Builder<String, Builder> {
        private Supplier<KeyMapping> keyBindingSupplier;

        public Builder keyBindingSupplier(Supplier<KeyMapping> keyBindingSupplier) {
            this.keyBindingSupplier = keyBindingSupplier;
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
