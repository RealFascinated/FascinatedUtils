package cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout;

import cc.fascinated.fascinatedutils.common.color.Colors;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.SettingCategory;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.KeybindSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.gui.components.DropdownButtonNode;
import cc.fascinated.fascinatedutils.gui.components.DropdownController;
import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.content.ColorField;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.control.KeybindNode;
import cc.fascinated.fascinatedutils.gui.node.control.SliderNode;
import cc.fascinated.fascinatedutils.gui.node.control.SwitchNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Builds the scrollable list of setting rows (top-level settings followed by category sections) used by the
 * module detail page and the global settings tab.
 */
public class SettingSectionsBuilder {

    private static final int ROW_HEIGHT = 36;
    private static final int ROW_PADDING = 15;
    private static final int SECTION_GAP = 6;
    private static final int GROUP_GAP = 14;
    private static final int SUB_SETTING_INDENT = UiMetrics.SPACE_MD;
    private static final int SLIDER_WIDTH = 125;
    private static final int HEADING_HEIGHT = 12;

    private final Translator translator;
    private final Runnable save;
    private final Runnable refresh;
    private final Consumer<ColorSetting> openColorPicker;
    private final DropdownController dropdown;
    private final UiState<Set<Setting<?>>> expandedSettings;
    private final String searchLower;

    /**
     * Creates a builder bound to one persistence target.
     *
     * @param save            persists the owning module or registry after a setting changed
     * @param refresh         rebuilds the screen when a change alters which rows are visible
     * @param openColorPicker opens the shared color picker for a color setting
     * @param dropdown        opens the dropdown list for an enum setting that opts into one
     * @param expandedSettings parents whose sub-settings are unfolded
     * @param searchLower      lowercased search query that unfolds parents of matching sub-settings, empty when not searching
     */
    public SettingSectionsBuilder(Translator translator, Runnable save, Runnable refresh, Consumer<ColorSetting> openColorPicker,
                                  DropdownController dropdown, UiState<Set<Setting<?>>> expandedSettings, String searchLower) {
        this.translator = translator;
        this.save = save;
        this.refresh = refresh;
        this.openColorPicker = openColorPicker;
        this.dropdown = dropdown;
        this.expandedSettings = expandedSettings;
        this.searchLower = searchLower;
    }

    /**
     * Builds the sections column.
     *
     * @param topLevelSettings settings registered outside any category
     * @param categories       category blocks shown after the top-level settings
     * @return a full-width column node, or {@code null} when nothing is renderable
     */
    public PositionedNode<?> build(List<Setting<?>> topLevelSettings, List<SettingCategory> categories) {
        PositionedNode<?> column = new PositionedNode<>().fullWidth().columnGap(GROUP_GAP);
        boolean any = false;
        List<Setting<?>> topLevel = renderableRoots(topLevelSettings);
        if (!topLevel.isEmpty()) {
            column.addChild(section(null, topLevel));
            any = true;
        }
        for (SettingCategory category : categories) {
            List<Setting<?>> renderable = renderableRoots(category.settings());
            if (renderable.isEmpty()) {
                continue;
            }
            String headerText = category.displayNameKey() == null || category.displayNameKey().isBlank() ? "" : translator.translate(category.displayNameKey());
            column.addChild(section(headerText, renderable));
            any = true;
        }
        return any ? column : null;
    }

    /**
     * Picks the top-level settings that get a row. Locked settings are left out entirely, so an empty result also
     * hides the section heading.
     *
     * @param settings the settings of one section, sub-settings included
     * @return the unlocked top-level settings in their original order
     */
    private static List<Setting<?>> renderableRoots(List<Setting<?>> settings) {
        List<Setting<?>> renderable = new ArrayList<>();
        for (Setting<?> setting : settings) {
            if (setting.isSubSetting() || setting.isLocked()) {
                continue;
            }
            renderable.add(setting);
        }
        return renderable;
    }

    /**
     * Whether a setting, or any sub-setting its row can currently show, matches a search query.
     *
     * @param setting     the setting to check
     * @param translator  the active translations for the UI
     * @param queryLower  the lowercased query
     * @return true when the setting belongs in the search results
     */
    public static boolean matchesWithSubSettings(Setting<?> setting, Translator translator, String queryLower) {
        return setting.matchesSearch(translator, queryLower) || subSettingMatches(setting, translator, queryLower);
    }

    private static boolean subSettingMatches(Setting<?> setting, Translator translator, String queryLower) {
        return visibleSubSettings(setting).stream().anyMatch(subSetting -> matchesWithSubSettings(subSetting, translator, queryLower));
    }

    private static List<Setting<?>> visibleSubSettings(Setting<?> setting) {
        List<Setting<?>> visible = new ArrayList<>();
        for (Setting<?> subSetting : setting.getVisibleSubSettings()) {
            if (!subSetting.isLocked()) {
                visible.add(subSetting);
            }
        }
        return visible;
    }

    private void addRows(Setting<?> setting, int depth, List<PositionedNode<?>> rows) {
        List<Setting<?>> subSettings = visibleSubSettings(setting);
        boolean expanded = !subSettings.isEmpty() && (expandedSettings.get().contains(setting)
                || !searchLower.isEmpty() && subSettingMatches(setting, translator, searchLower));
        rows.add(buildRow(setting, depth, !subSettings.isEmpty(), expanded));
        if (expanded) {
            for (Setting<?> subSetting : subSettings) {
                addRows(subSetting, depth + 1, rows);
            }
        }
    }

    private void toggleExpanded(Setting<?> setting) {
        Set<Setting<?>> next = new HashSet<>(expandedSettings.get());
        if (!next.remove(setting)) {
            next.add(setting);
        }
        expandedSettings.set(next);
    }

    private PositionedNode<?> section(String heading, List<Setting<?>> settings) {
        List<PositionedNode<?>> rows = new ArrayList<>();
        for (Setting<?> setting : settings) {
            addRows(setting, 0, rows);
        }
        int cardHeight = rows.size() * ROW_HEIGHT + (rows.size() - 1);
        RectNode card = new RectNode().setCornerRadius(UiMetrics.CARD_RADIUS).setFillResolver(UiTheme::surfaceCard).setBorderResolver(UiTheme::cardBorder).fullWidth().height(cardHeight).columnGap(0);
        for (int index = 0; index < rows.size(); index++) {
            if (index > 0) {
                card.addChild(new RectNode().setFillResolver(UiTheme::rowDivider).left(ROW_PADDING).right(ROW_PADDING).height(1));
            }
            card.addChild(rows.get(index));
        }
        boolean hasHeading = heading != null && !heading.isBlank();
        PositionedNode<?> group = new PositionedNode<>().fullWidth().height(cardHeight + (hasHeading ? HEADING_HEIGHT + SECTION_GAP : 0)).columnGap(SECTION_GAP);
        if (hasHeading) {
            String upperHeading = heading.toUpperCase(Locale.ROOT);
            group.addChild(new TextNode(() -> upperHeading)
                    .setBold(true)
                    .setTextSize(TextSize.HEADING)
                    .setColorResolver(UiTheme::textSubtle)
                    .setTextAlign(0f, 0.5f)
                    .fullWidth()
                    .height(HEADING_HEIGHT));
        }
        group.addChild(card);
        return group;
    }

    private PositionedNode<?> buildRow(Setting<?> setting, int depth, boolean expandable, boolean expanded) {
        PositionedNode<?> row = new PositionedNode<>().setKey(setting).fullWidth().height(ROW_HEIGHT).rowGap(0);
        row.left(ROW_PADDING + depth * SUB_SETTING_INDENT).right(ROW_PADDING);
        TextNode label = new TextNode(() -> setting.getName(translator))
                .setColorResolver(theme -> depth > 0 ? theme.textMuted() : theme.textPrimary());
        label.alignY(0.5f);
        if (expandable) {
            row.addChild(new DisclosureNode(label, expanded, () -> toggleExpanded(setting)));
        }
        else {
            row.addChild(label);
        }
        // Everything after the spacer brings its own gap. A row gap would also apply before the spacer, which costs
        // narrow rows a second gap.
        row.addChild(new SpacerNode());
        row.addChild(resetControl(setting).left(IconSlot.ROW_GAP));

        switch (setting) {
            case BooleanSetting booleanSetting -> row.addChild(booleanControl(booleanSetting).left(IconSlot.ROW_GAP));
            case SliderSetting sliderSetting -> {
                row.addChild(sliderControl(sliderSetting).left(IconSlot.ROW_GAP));
                row.addChild(new SliderValueNode(sliderSetting)
                        .setColorResolver(UiTheme::textMuted)
                        .setTextAlign(1f, 0.5f)
                        .alignY(0.5f)
                        .left(IconSlot.ROW_GAP));
            }
            case EnumSetting<?> enumSetting -> row.addChild(enumControl(enumSetting).left(IconSlot.ROW_GAP));
            case KeybindSetting keybindSetting ->
                    row.addChild(new KeybindNode(keybindSetting).height(UiMetrics.COMPACT_CONTROL_HEIGHT).alignY(0.5f).left(IconSlot.ROW_GAP));
            case ColorSetting colorSetting -> row.addChild(new ColorField(colorSetting::getResolvedArgb,
                    () -> Colors.rgbHex(colorSetting.getValue().getPackedArgb()),
                    () -> openColorPicker.accept(colorSetting), UiMetrics.COMPACT_CONTROL_HEIGHT)
                    .alignY(0.5f)
                    .left(IconSlot.ROW_GAP));
            default -> {
            }
        }
        row.setTooltip(() -> setting.getTooltip(translator));
        return row;
    }

    /**
     * Builds the reset slot that sits just left of a row's control. The slot is always reserved, so showing or hiding
     * the icon never moves the control.
     *
     * @param setting the setting the row edits
     * @return the slot holding the reset button
     */
    private IconSlot resetControl(Setting<?> setting) {
        SettingResetButton resetButton = new SettingResetButton(setting, () -> {
            setting.resetToDefault();
            save.run();
            refresh.run();
        });
        resetButton.setTooltip(() -> setting.isDefault() ? null : translator.translate("alumite.setting.ui.setting_reset.tooltip"));
        return new IconSlot(resetButton);
    }

    private SwitchNode booleanControl(BooleanSetting setting) {
        SwitchNode switchNode = new SwitchNode().setChecked(setting.isEnabled());
        switchNode.alignY(0.5f);
        switchNode.setOnChange(checked -> {
            setting.setValue(checked);
            save.run();
            if (setting.hasSubSettings()) {
                refresh.run();
            }
        });
        return switchNode;
    }

    private SliderNode sliderControl(SliderSetting setting) {
        SliderNode slider = new SliderNode(setting.getMin(), setting.getMax(), () -> setting.getValue().floatValue(), setting::setValue);
        slider.setStep(setting.getStep());
        slider.setOnCommit(save);
        slider.width(SLIDER_WIDTH).alignY(0.5f);
        return slider;
    }

    /**
     * Builds the control of an enum setting: a dropdown list when the setting opts in, otherwise a button that cycles
     * through the constants.
     *
     * @param setting the enum setting the row edits
     * @return the control, the same height as the other compact controls
     */
    private ButtonNode enumControl(EnumSetting<?> setting) {
        ButtonNode button = setting.isDropdown()
                ? new DropdownButtonNode<>(setting, dropdown, save, renderFrame ->
                        renderFrame.measureTextWidth(setting.getName(translator), false) + IconSlot.WIDTH + 2 * IconSlot.ROW_GAP)
                : new ButtonNode(setting::formatValueForDisplay).setOnPress(() -> {
                    setting.cycleNextConstant();
                    save.run();
                });
        button.height(UiMetrics.COMPACT_CONTROL_HEIGHT).alignY(0.5f);
        return button;
    }
}
