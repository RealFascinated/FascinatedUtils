package cc.fascinated.fascinatedutils.systems.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudWidgetAppearanceBuilders;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;

import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.SettingCategoryGrouper;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import lombok.Getter;

import java.util.*;

public abstract class HudHostModule extends Module {
    public static final float UTILITY_WIDGET_MIN_WIDTH = 90f;

    public static final String SETTING_BACKGROUND = "background";
    public static final String SETTING_ROUNDED_CORNERS = "rounded_corners";
    public static final String SETTING_ROUNDING_RADIUS = "rounding_radius";
    public static final String SETTING_SHOW_BORDER = "show_border";
    public static final String SETTING_BORDER_THICKNESS = "border_thickness";
    public static final String SETTING_BACKGROUND_COLOR = "hud_background_color";
    public static final String SETTING_BORDER_COLOR = "hud_border_color";
    public static final String SETTING_PADDING = "hud_padding";
    public static final String SETTING_TEXT_SHADOW = "text_shadow";
    public static final String SETTING_REMOVE_MIN_WIDTH = "remove_min_width";

    @Getter
    private final HudDefaults hudDefaults;
    private final String settingsTranslationSuffix;
    private final List<HudPanel> registeredHudPanelsList = new ArrayList<>();
    private BooleanSetting showBackground;
    private BooleanSetting roundedCorners;
    private SliderSetting roundingRadius;
    private BooleanSetting showBorder;
    private SliderSetting borderThickness;
    private ColorSetting backgroundColor;
    private ColorSetting borderColor;
    private SliderSetting padding;
    private BooleanSetting textShadow;
    private BooleanSetting removeMinimumWidth;
    /** Measures and lays out text for every panel this module hosts. */
    protected final TextService textService;

    protected HudHostModule(Translator translator, TextService textService, ModuleId moduleId, String settingsTranslationSuffix, String displayName, HudDefaults defaults) {
        super(translator, moduleId, displayName, ModuleCategory.HUD, defaults.defaultState());
        this.textService = textService;
        this.settingsTranslationSuffix = settingsTranslationSuffix;
        this.hudDefaults = defaults;
        setEnabled(defaults.defaultState());
    }

    /**
     * Default state of the background toggle; hosts that start without a background override this.
     *
     * @return the default background toggle state
     */
    protected boolean appearanceDefaultShowBackground() {
        return true;
    }

    /**
     * Default padding in pixels; hosts that sit flush against their content override this.
     *
     * @return the default padding value
     */
    protected float appearanceDefaultPadding() {
        return 5f;
    }

    /**
     * Registers the shared appearance settings. Call once from the host constructor, at the point where the block belongs in the settings list.
     *
     * @param includeRemoveMinimumWidth whether this host exposes the remove-minimum-width toggle
     */
    protected final void addAppearanceSettings(boolean includeRemoveMinimumWidth) {
        HudWidgetAppearanceBuilders builders = new HudWidgetAppearanceBuilders(getTranslator());
        showBackground = builders.showBackground().defaultValue(appearanceDefaultShowBackground()).build();
        roundedCorners = builders.roundedCorners().build();
        roundingRadius = builders.roundingRadius().build();
        showBorder = builders.showBorder().build();
        borderThickness = builders.borderThickness().build();
        backgroundColor = builders.backgroundColor().build();
        borderColor = builders.borderColor().build();
        padding = builders.padding().defaultValue(appearanceDefaultPadding()).build();
        textShadow = builders.textShadow().build();
        addSetting(showBackground);
        addSetting(roundedCorners);
        addSetting(showBorder);
        addSetting(roundingRadius);
        addSetting(borderThickness);
        addSetting(backgroundColor);
        addSetting(borderColor);
        showBackground.addSubSetting(backgroundColor);
        roundedCorners.addSubSetting(roundingRadius);
        showBorder.addSubSetting(borderThickness);
        showBorder.addSubSetting(borderColor);
        if (includeRemoveMinimumWidth) {
            removeMinimumWidth = builders.removeMinimumWidth().build();
            addSetting(removeMinimumWidth);
        }
        addSetting(padding);
        addSetting(textShadow);
    }

    /**
     * Builds a translation key below this host's module prefix.
     *
     * @param name key suffix, such as {@code hud.cps}
     * @return {@code alumite.module.<host>.<name>}
     */
    public String translationKey(String name) {
        return "alumite.module." + settingsTranslationSuffix + "." + name;
    }

    /**
     * Lists the panels this host registered; every host registers exactly one.
     *
     * @return an unmodifiable view of the registered panels
     */
    public List<HudPanel> registeredHudPanels() {
        return Collections.unmodifiableList(registeredHudPanelsList);
    }

    /**
     * Whether the remove-minimum-width toggle is registered and enabled, which lets panels drop their base minimum width.
     *
     * @return {@code true} when the minimum width should be ignored
     */
    public boolean isRemoveMinimumWidthEnabled() {
        return removeMinimumWidth != null && removeMinimumWidth.isEnabled();
    }

    protected void registerHudPanel(HudPanel panel) {
        registeredHudPanelsList.add(panel);
    }

    public float getPaddingValue() {
        return padding.getValue().floatValue();
    }

    public boolean isTextShadowEnabled() {
        return textShadow.isEnabled();
    }

    public float getCornerRadius() {
        if (!roundedCorners.isEnabled()) {
            return 0f;
        }
        return roundingRadius.getValue().floatValue();
    }

    /**
     * The fill colour of the panel background.
     *
     * @return packed ARGB, or {@code 0} while the background is off
     */
    public int backgroundArgb() {
        return showBackground.isEnabled() ? backgroundColor.getResolvedArgb() : 0;
    }

    /**
     * The colour of the panel border.
     *
     * @return packed ARGB, or {@code 0} while the border is off
     */
    public int borderArgb() {
        return showBorder.isEnabled() ? borderColor.getResolvedArgb() : 0;
    }

    public float getBorderThicknessValue() {
        return borderThickness.getValue().floatValue();
    }

    /**
     * Whether this module paints a background or border behind its HUD panels.
     *
     * @return true when a background or border is enabled
     */
    public boolean drawsPanelChrome() {
        return showBackground.isEnabled() || showBorder.isEnabled();
    }

    @Override
    protected String settingTranslationKeyPrefix(Setting<?> setting) {
        return "alumite.module." + settingsTranslationSuffix;
    }

    @Override
    public void resetToDefault() {
        super.resetToDefault();
        setEnabled(hudDefaults.defaultState());
        for (HudPanel hudPanel : registeredHudPanelsList) {
            hudPanel.resetPanelLayoutDefaults();
        }
    }

    @Override
    public JsonElement serialize(Gson gson) {
        JsonObject root = super.serialize(gson).getAsJsonObject();
        JsonObject hudPanelsJson = new JsonObject();
        for (HudPanel hudPanel : registeredHudPanelsList) {
            hudPanelsJson.add(hudPanel.getId(), hudPanel.getHudState().toJson());
        }
        root.add("hudPanels", hudPanelsJson);
        return root;
    }

    @Override
    public Module deserialize(JsonElement data, Gson gson) {
        super.deserialize(data, gson);
        if (!data.isJsonObject()) {
            return this;
        }
        JsonObject root = data.getAsJsonObject();
        deserializeHudLayouts(root);
        return this;
    }

    void deserializeHudLayouts(JsonObject root) {
        JsonObject hudPanelsJson = root.has("hudPanels") && root.get("hudPanels").isJsonObject() ? root.get("hudPanels").getAsJsonObject() : null;
        if (hudPanelsJson != null && !registeredHudPanelsList.isEmpty()) {
            for (HudPanel hudPanel : registeredHudPanelsList) {
                String panelKey = hudPanel.getId();
                JsonElement panelElement = hudPanelsJson.get(panelKey);
                if (panelElement != null && panelElement.isJsonObject()) {
                    hudPanel.getHudState().readJson(panelElement.getAsJsonObject());
                }
            }
        }
    }

    @Override
    public List<Setting<?>> getSettings() {
        return SettingCategoryGrouper.topLevelInRegistrationOrder(getAllSettings());
    }

}
