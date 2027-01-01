package cc.fascinated.fascinatedutils.systems.hud.appearance;

import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class HudWidgetAppearanceBuilders {

    private final Translator translator;

    public HudWidgetAppearanceBuilders(Translator translator) {
        this.translator = translator;
    }

    private Supplier<String> displayName(String key) {
        return () -> translator.translate(key + ".display_name");
    }

    private Supplier<@Nullable String> tooltip(String key) {
        return () -> {
            String desc = key + ".description";
            return translator.has(desc) ? translator.translate(desc) : null;
        };
    }

    private <T, B extends Setting.Builder<T, B>> B appearance(B builder, String id, String translationKey) {
        return builder.id(id).displayName(displayName(translationKey)).tooltip(tooltip(translationKey)).categoryDisplayKey(Module.APPEARANCE_CATEGORY_DISPLAY_KEY);
    }

    public BooleanSetting.Builder showBackground() {
        return appearance(BooleanSetting.builder(), HudHostModule.SETTING_BACKGROUND, "alumite.module.background");
    }

    public ColorSetting.Builder backgroundColor() {
        return appearance(ColorSetting.builder(), HudHostModule.SETTING_BACKGROUND_COLOR, "alumite.module.hud_background_color").defaultValue(new SettingColor(0, 0, 0, 85));
    }

    public BooleanSetting.Builder roundedCorners() {
        return appearance(BooleanSetting.builder(), HudHostModule.SETTING_ROUNDED_CORNERS, "alumite.module.rounded_corners").defaultValue(true);
    }

    public SliderSetting.Builder roundingRadius() {
        return appearance(SliderSetting.builder(), HudHostModule.SETTING_ROUNDING_RADIUS, "alumite.module.rounding_radius").defaultValue(6f).minValue(1f).maxValue(12f).step(1f);
    }

    public BooleanSetting.Builder showBorder() {
        return appearance(BooleanSetting.builder(), HudHostModule.SETTING_SHOW_BORDER, "alumite.module.show_border").defaultValue(false);
    }

    public SliderSetting.Builder borderThickness() {
        return appearance(SliderSetting.builder(), HudHostModule.SETTING_BORDER_THICKNESS, "alumite.module.border_thickness").defaultValue(2f).minValue(1f).maxValue(3f).step(1f);
    }

    public ColorSetting.Builder borderColor() {
        return appearance(ColorSetting.builder(), HudHostModule.SETTING_BORDER_COLOR, "alumite.module.hud_border_color").defaultValue(new SettingColor(208, 215, 225, 192));
    }

    public SliderSetting.Builder padding() {
        return appearance(SliderSetting.builder(), HudHostModule.SETTING_PADDING, "alumite.module.hud_padding").minValue(0f).maxValue(16f).step(1f);
    }

    public BooleanSetting.Builder textShadow() {
        return appearance(BooleanSetting.builder(), HudHostModule.SETTING_TEXT_SHADOW, "alumite.module.text_shadow").defaultValue(true);
    }

    public BooleanSetting.Builder removeMinimumWidth() {
        return appearance(BooleanSetting.builder(), HudHostModule.SETTING_REMOVE_MIN_WIDTH, "alumite.module.remove_min_width").defaultValue(false);
    }

}
