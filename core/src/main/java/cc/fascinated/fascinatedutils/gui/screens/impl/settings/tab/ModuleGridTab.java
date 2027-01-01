package cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.InputHost;
import cc.fascinated.fascinatedutils.gui.components.ScrollHost;
import cc.fascinated.fascinatedutils.gui.components.content.EmptyState;
import cc.fascinated.fascinatedutils.gui.components.content.ListRow;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.control.SwitchNode;
import cc.fascinated.fascinatedutils.gui.node.display.media.TextureNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextInputNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextParser;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingsLayout;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.state.ModuleSort;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.state.SettingsState;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.config.ModConfig;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * The module grid page: a toolbar of category filters, sort and the enabled count above a list of module rows,
 * in two columns when the window is wide enough. A row opens the module's settings from its name or gear; only its switch toggles the module.
 */
@RequiredArgsConstructor
public class ModuleGridTab implements SettingsTab {

    public static final String SEARCH_NODE_ID = "modules.search";

    private static final int ENABLED_COUNT_MIN_MAIN_WIDTH = 560;
    private static final int ROW_ICON_SIZE = 18;

    private final SettingsTabContext context;
    private final Translator translator;
    private final Settings settings;

    @Override
    public void buildHeader(PositionedNode<?> header) {
        UiState<String> search = context.getState().moduleSearch();
        header.addChild(new TextNode(() -> translator.translate(SettingsTabType.MODULES.getTitleKey())).setBold(true).setTextSize(TextSize.TITLE).alignY(0.5f));
        header.addChild(new SpacerNode());
        TextInputNode<String> searchInput = new TextInputNode<>(TextParser.STRING, context.getTextInput())
                .setLeadingIcon(ModUiTextures.SEARCH.texture())
                .setPlaceholder(translator.translate("alumite.setting.shell.search_modules"))
                .setOnChange(search::set)
                .setValue(search.get());
        searchInput.setNodeId(SEARCH_NODE_ID);
        header.addChild(new InputHost(searchInput, UiMetrics.SEARCH_WIDTH));
    }

    @Override
    public void buildContents(PositionedNode<?> contents) {
        SettingsState state = context.getState();
        UiState<String> search = state.moduleSearch();
        UiState<ModuleCategory> filter = state.moduleFilter();

        String searchLower = search.get().toLowerCase(Locale.ROOT);
        List<Module> modules = new ArrayList<>(ModuleRegistry.INSTANCE.getModules().stream()
                .filter(module -> !module.isHidden())
                .filter(module -> filter.get() == null || module.getCategory() == filter.get())
                .filter(module -> searchLower.isEmpty() || module.matchesSearch(searchLower))
                .toList());
        modules.sort(settings.getModuleSort().getValue().comparator());

        SettingsLayout layout = context.getLayout();
        contents.addChild(buildToolbar());
        int listHeight = layout.getContentHeight() - SettingsLayout.CONTROL_HEIGHT - SettingsLayout.CELL_GAP_Y;
        if (modules.isEmpty()) {
            PositionedNode<?> area = new PositionedNode<>().fullWidth().height(listHeight);
            area.addChild(noResultsState(search, filter));
            contents.addChild(area);
            return;
        }
        ScrollColumnNode list = new ScrollColumnNode().setGap(UiMetrics.LIST_ROW_GAP)
                .setContentBottomPadding(SettingsLayout.CONTENT_PADDING_Y)
                .alwaysReserveScrollbar()
                .persistScroll("modules.grid");
        for (int index = 0; index < modules.size(); index += layout.getGridColumns()) {
            PositionedNode<?> row = new PositionedNode<>().fullWidth().height(UiMetrics.LIST_ROW_HEIGHT).rowGap(SettingsLayout.CELL_GAP_X);
            for (int column = index; column < Math.min(index + layout.getGridColumns(), modules.size()); column++) {
                row.addChild(moduleRow(modules.get(column)));
            }
            list.addChild(row);
        }
        contents.addChild(new ScrollHost(list, listHeight));
    }

    /**
     * Builds the first line of the contents: the category filters, the sort cycle and, when the main column is wide
     * enough, the enabled count.
     *
     * @return the toolbar row
     */
    private PositionedNode<?> buildToolbar() {
        UiState<ModuleCategory> filter = context.getState().moduleFilter();
        PositionedNode<?> toolbar = new PositionedNode<>().fullWidth().right(ScrollColumnNode.SCROLLBAR_RESERVE)
                .height(SettingsLayout.CONTROL_HEIGHT).rowGap(UiMetrics.SPACE_XS);
        toolbar.addChild(filterButton(() -> translator.translate("alumite.setting.shell.filter_all"), null, filter));
        for (ModuleCategory category : ModuleCategory.values()) {
            toolbar.addChild(filterButton(() -> category.getDisplayName(translator), category, filter));
        }
        toolbar.addChild(new SpacerNode());
        EnumSetting<ModuleSort> sort = settings.getModuleSort();
        toolbar.addChild(new ButtonNode(() -> translator.translate("alumite.setting.shell.sort", sort.getValue().displayName(translator)))
                .setVariant(ButtonNode.ButtonVariant.DEFAULT)
                .setTextSize(TextSize.SMALL)
                .height(UiMetrics.COMPACT_CONTROL_HEIGHT)
                .alignY(0.5f)
                .setOnPress(() -> {
                    sort.cycleNextConstant();
                    ModConfig.config().save();
                }));
        if (context.getLayout().getMainWidth() < ENABLED_COUNT_MIN_MAIN_WIDTH) {
            return toolbar;
        }
        List<Module> allModules = ModuleRegistry.INSTANCE.getModules().stream().filter(module -> !module.isHidden()).toList();
        // The toolbar's row gap is SPACE_XS, so the count adds the rest of the SPACE_MD gap as its leading margin.
        toolbar.addChild(new TextNode(() -> translator.translate("alumite.setting.shell.enabled_count",
                allModules.stream().filter(Module::isEnabled).count(), allModules.size()))
                .setTextSize(TextSize.SMALL)
                .setColorResolver(UiTheme::textSubtle)
                .left(UiMetrics.SPACE_MD - UiMetrics.SPACE_XS)
                .alignY(0.5f));
        return toolbar;
    }

    private EmptyState noResultsState(UiState<String> search, UiState<ModuleCategory> filter) {
        return new EmptyState(null,
                () -> translator.translate("alumite.setting.shell.no_results_title"),
                () -> translator.translate("alumite.setting.shell.no_results_hint"),
                new ButtonNode(() -> translator.translate("alumite.setting.shell.clear_filters"))
                        .setOnPress(() -> {
                            search.set("");
                            filter.set(null);
                        }));
    }

    /**
     * Builds one category filter chip. The selected chip gets a tinted fill and bold text; the others are plain text.
     *
     * @param label supplies the chip text
     * @param category the category the chip filters by, or {@code null} for all modules
     * @param filter the active category filter
     * @return the chip button
     */
    private ButtonNode filterButton(Supplier<String> label, @Nullable ModuleCategory category, UiState<ModuleCategory> filter) {
        return new ButtonNode(label)
                .setTextSize(TextSize.SMALL)
                .setVariant(() -> filter.get() == category ? ButtonNode.ButtonVariant.SELECTED : ButtonNode.ButtonVariant.GHOST)
                .setFillResolver(theme -> filter.get() == category ? theme.chipSelectedFill() : 0)
                .setLabelColorResolver(theme -> filter.get() == category ? theme.textPrimary() : theme.textSubtle())
                .height(UiMetrics.COMPACT_CONTROL_HEIGHT)
                .alignY(0.5f)
                .setOnPress(() -> filter.set(category));
    }

    /**
     * Builds one module row. The row and its gear open the module's settings; the switch only toggles the module and
     * keeps its own hover while the rest of the row highlights.
     *
     * @param module the module the row stands for
     * @return the row card, sized to one grid cell
     */
    private ModuleRowNode moduleRow(Module module) {
        SwitchNode enabledSwitch = new SwitchNode().setCompact().setChecked(module.isEnabled());
        enabledSwitch.alignY(0.5f);
        enabledSwitch.setOnChange(checked -> {
            module.setEnabled(checked);
            module.markUsed();
            ModConfig.profiles().saveModule(module);
        });
        enabledSwitch.setDisabled(() -> module.getActiveRestriction().isPresent());
        enabledSwitch.setTooltip(() -> context.restrictionReason(module));

        ModuleRowNode row = new ModuleRowNode(() -> openModuleDetail(module), enabledSwitch::isHovered);
        int cellWidth = context.getLayout().getGridCellWidth();
        int nameWidth = ListRow.remainingWidth(cellWidth, ROW_ICON_SIZE, IconSlot.WIDTH, SwitchNode.COMPACT_TRACK_WIDTH);
        row.width(cellWidth);
        row.setItems(content -> {
            content.addChild(new TextureNode()
                    .setTexture(module.getIcon().texture())
                    .setTintResolver(theme -> module.isEnabled() ? theme.textPrimary() : theme.textDisabled())
                    .size(ROW_ICON_SIZE).alignY(0.5f));
            content.addChild(ListRow.name(module::getDisplayName, nameWidth)
                    .setColorResolver(theme -> module.isEnabled() ? theme.textPrimary() : theme.textMuted()));
            ButtonNode gear = new ButtonNode()
                    .setIconCenter(ModUiTextures.SETTINGS.texture())
                    .setOnPress(() -> openModuleDetail(module));
            gear.setTooltip(() -> translator.translate("alumite.setting.shell.module_options"));
            content.addChild(new IconSlot(gear));
            content.addChild(enabledSwitch);
        });
        return row;
    }

    private void openModuleDetail(Module module) {
        SettingsState state = context.getState();
        state.detailSearch().set("");
        module.markUsed();
        ModConfig.profiles().saveModule(module);
        state.openModule().set(module);
    }
}
