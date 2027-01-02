package cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab;

import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingSectionsBuilder;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingsLayout;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.SettingCategoryGrouper;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.ScrollHost;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.popup.ConfirmPopupNode;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.systems.config.ModConfig;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * The global settings page: every registered setting outside of modules.
 */
@RequiredArgsConstructor
public class GlobalSettingsTab implements SettingsTab {

    private final SettingsTabContext context;
    private final Translator translator;
    private final Settings settings;

    @Override
    public void buildHeader(PositionedNode<?> header) {
        header.addChild(new TextNode(() -> translator.translate(SettingsTabType.SETTINGS.getTitleKey())).setBold(true).setTextSize(TextSize.TITLE).alignY(0.5f));
        header.addChild(new SpacerNode());
        ButtonNode resetButton = new ButtonNode()
                .setIconCenter(ModUiTextures.REFRESH.texture())
                .setOnPress(() -> context.getState().settingsReset().set(true));
        resetButton.setTooltip(() -> translator.translate("alumite.setting.shell.settings_reset.tooltip"));
        header.addChild(new IconSlot(resetButton));
    }

    @Override
    public void buildContents(PositionedNode<?> contents) {
        List<Setting<?>> allSettings = settings.getSettings().stream()
                .filter(setting -> setting != settings.getModuleSort())
                .toList();
        Runnable save = () -> ModConfig.config().save();
        SettingSectionsBuilder sections = new SettingSectionsBuilder(translator, save, context.getRefresh(),
                setting -> context.getColorPicker().open(setting.getValue(), newColor -> {
                    setting.setValue(newColor);
                    save.run();
                }),
                context.getDropdown(), context.getState().expandedSettings(), "");
        PositionedNode<?> sectionsNode = sections.build(
                SettingCategoryGrouper.topLevelInRegistrationOrder(allSettings),
                SettingCategoryGrouper.categoriesInRegistrationOrder(allSettings));

        ScrollColumnNode list = new ScrollColumnNode().setGap(SettingsLayout.CELL_GAP_Y)
                .setContentBottomPadding(SettingsLayout.CONTENT_PADDING_Y)
                .alwaysReserveScrollbar()
                .persistScroll("settings.registry");
        list.addChild(sectionsNode);
        contents.addChild(new ScrollHost(list, context.getLayout().getContentHeight()));
    }

    @Override
    public void addPopups(PositionedNode<?> root) {
        UiState<Boolean> resetOpen = context.getState().settingsReset();
        if (!resetOpen.get()) {
            return;
        }
        root.addChild(new ConfirmPopupNode(translator)
                .setTitle(translator.translate("alumite.setting.shell.settings_reset_popup_title"))
                .setDescription(translator.translate("alumite.setting.shell.settings_reset_popup_message"))
                .setConfirmLabel(translator.translate("alumite.setting.shell.settings_reset_popup_confirm"))
                .setDestructive()
                .setOnCancel(() -> resetOpen.set(false))
                .setOnConfirm(() -> {
                    resetOpen.set(false);
                    settings.resetToDefault();
                    ModConfig.config().save();
                    context.getRefresh().run();
                }));
    }
}
