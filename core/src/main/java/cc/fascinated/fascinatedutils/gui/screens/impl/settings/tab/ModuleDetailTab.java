package cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.SettingCategory;
import cc.fascinated.fascinatedutils.gui.components.BackButton;
import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.InputHost;
import cc.fascinated.fascinatedutils.gui.components.ScrollHost;
import cc.fascinated.fascinatedutils.gui.components.content.EmptyState;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.control.SwitchNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextInputNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextParser;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.node.popup.ConfirmPopupNode;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingSectionsBuilder;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingsLayout;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.state.SettingsState;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.config.ModConfig;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;

/**
 * The detail page of one module: its enable switch, a settings search and the module's setting rows.
 */
@RequiredArgsConstructor
public class ModuleDetailTab implements SettingsTab {

    public static final String SEARCH_NODE_ID = "detail.search";

    private static final int HEADER_SEARCH_MIN_MAIN_WIDTH = 560;

    private final SettingsTabContext context;
    private final Translator translator;
    private final Module module;

    @Override
    public void buildHeader(PositionedNode<?> header) {
        SettingsState state = context.getState();
        header.addChild(new IconSlot(new BackButton(translator, () -> state.openModule().set(null))));
        header.addChild(new TextNode(module::getDisplayName).setBold(true).setTextSize(TextSize.TITLE).alignY(0.5f));
        SwitchNode enabledSwitch = new SwitchNode().setChecked(module.isEnabled());
        enabledSwitch.alignY(0.5f);
        enabledSwitch.setOnChange(checked -> {
            module.setEnabled(checked);
            module.markUsed();
            ModConfig.profiles().saveModule(module);
        });
        enabledSwitch.setDisabled(() -> module.getActiveRestriction().isPresent());
        enabledSwitch.setTooltip(() -> context.restrictionReason(module));
        // The title's glyphs stop short of its measured width, so the switch sits one unit left to match the other gaps.
        PositionedNode<?> switchSlot = new PositionedNode<>().size(SwitchNode.TRACK_WIDTH, SettingsLayout.CONTROL_HEIGHT);
        enabledSwitch.left(-1);
        switchSlot.addChild(enabledSwitch);
        header.addChild(switchSlot);
        header.addChild(new SpacerNode());
        if (fitsSearchInHeader()) {
            header.addChild(new InputHost(searchInput(), UiMetrics.SEARCH_WIDTH));
        }
        ButtonNode resetButton = new ButtonNode()
                .setIconCenter(ModUiTextures.REFRESH.texture())
                .setOnPress(() -> state.moduleReset().set(true));
        resetButton.setTooltip(() -> translator.translate("alumite.setting.ui.reset.tooltip"));
        header.addChild(new IconSlot(resetButton));
    }

    /**
     * In a narrow window a long module name leaves no room for the search box, so it moves to its own line.
     */
    private boolean fitsSearchInHeader() {
        return context.getLayout().getMainWidth() >= HEADER_SEARCH_MIN_MAIN_WIDTH;
    }

    private TextInputNode<String> searchInput() {
        UiState<String> search = context.getState().detailSearch();
        TextInputNode<String> searchInput = new TextInputNode<>(TextParser.STRING, context.getTextInput())
                .setLeadingIcon(ModUiTextures.SEARCH.texture())
                .setPlaceholder(translator.translate("alumite.setting.shell.search_settings"))
                .setOnChange(search::set)
                .setValue(search.get());
        searchInput.setNodeId(SEARCH_NODE_ID);
        return searchInput;
    }

    @Override
    public void buildContents(PositionedNode<?> contents) {
        String searchLower = context.getState().detailSearch().get().toLowerCase(Locale.ROOT);
        boolean filtering = !searchLower.isBlank() && !module.getDisplayName().toLowerCase(Locale.ROOT).contains(searchLower);
        List<Setting<?>> topLevel = module.getSettings().stream()
                .filter(setting -> !filtering || SettingSectionsBuilder.matchesWithSubSettings(setting, translator, searchLower))
                .toList();
        List<SettingCategory> categories = new ArrayList<>();
        for (SettingCategory category : module.getSettingCategories()) {
            boolean categoryMatches = filtering && category.nameMatchesSearch(translator, searchLower);
            List<Setting<?>> matching = category.settings().stream()
                    .filter(setting -> !filtering || categoryMatches || SettingSectionsBuilder.matchesWithSubSettings(setting, translator, searchLower))
                    .toList();
            categories.add(new SettingCategory(category.displayNameKey(), matching));
        }

        Runnable save = () -> ModConfig.profiles().saveModule(module);
        SettingSectionsBuilder sections = new SettingSectionsBuilder(translator, save, context.getRefresh(),
                setting -> context.getColorPicker().open(setting.getValue(), newColor -> {
                    setting.setValue(newColor);
                    save.run();
                }),
                context.getState().expandedSettings(), filtering ? searchLower : "");
        PositionedNode<?> sectionsNode = sections.build(topLevel, categories);
        int listHeight = context.getLayout().getContentHeight();
        if (!fitsSearchInHeader()) {
            contents.addChild(new InputHost(searchInput(), context.getLayout().getListWidth()));
            listHeight -= SettingsLayout.CONTROL_HEIGHT + SettingsLayout.CELL_GAP_Y;
        }
        if (sectionsNode == null) {
            PositionedNode<?> area = new PositionedNode<>().fullWidth().height(listHeight);
            area.addChild(emptyState(module.getAllSettings().isEmpty()));
            contents.addChild(area);
            return;
        }
        ScrollColumnNode list = new ScrollColumnNode().setGap(SettingsLayout.CELL_GAP_Y)
                .setContentBottomPadding(SettingsLayout.CONTENT_PADDING_Y)
                .alwaysReserveScrollbar()
                .persistScroll("module.detail." + module.getModuleKey());
        list.addChild(sectionsNode);
        contents.addChild(new ScrollHost(list, listHeight));
    }

    private EmptyState emptyState(boolean noSettings) {
        if (noSettings) {
            return new EmptyState(null, () -> translator.translate("alumite.setting.shell.no_settings"), null, null);
        }
        return new EmptyState(null,
                () -> translator.translate("alumite.setting.shell.no_matching_settings_title"),
                () -> translator.translate("alumite.setting.shell.no_matching_settings_hint"), null);
    }

    @Override
    public void addPopups(PositionedNode<?> root) {
        UiState<Boolean> resetOpen = context.getState().moduleReset();
        if (!resetOpen.get()) {
            return;
        }
        root.addChild(new ConfirmPopupNode(translator)
                .setTitle(translator.translate("alumite.setting.shell.module_reset_popup_title"))
                .setDescription(translator.translate("alumite.setting.shell.module_reset_popup_message", module.getDisplayName()))
                .setConfirmLabel(translator.translate("alumite.setting.shell.module_reset_popup_confirm"))
                .setDestructive()
                .setOnCancel(() -> resetOpen.set(false))
                .setOnConfirm(() -> {
                    resetOpen.set(false);
                    module.resetToDefault();
                    ModConfig.profiles().saveModule(module);
                    context.getRefresh().run();
                }));
    }
}
