package cc.fascinated.fascinatedutils.gui.screens.impl.settings;

import cc.fascinated.fascinatedutils.client.branding.ModBranding;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.components.IconGhostButton;
import cc.fascinated.fascinatedutils.gui.components.ColorPickerController;
import cc.fascinated.fascinatedutils.gui.components.DropdownController;
import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.PanelCard;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.node.layout.DividerNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.render.RectCornerRoundMask;
import cc.fascinated.fascinatedutils.gui.screens.impl.hudeditor.HudEditorScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingsLayout;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.state.SettingsState;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.ModuleDetailTab;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.ModuleGridTab;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.SettingsTab;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.SettingsTabContext;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.SettingsTabType;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.Screens;
import cc.fascinated.fascinatedutils.platform.gui.screen.UiScreen;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import net.kyori.adventure.text.Component;
import org.jspecify.annotations.Nullable;

/**
 * Mod settings shell: a sidebar of tabs around a module grid with per-module detail pages, a profile manager and the
 * global settings registry. Each page is a {@link SettingsTab}; this screen only owns the window, the sidebar and the
 * header chrome.
 */
public class ModSettingsScreen extends UiScreen {
    private final Translator translator;

    private static final int BRAND_INSET = 18;
    private static final int NAV_INSET = 12;
    private static final int NAV_GAP = 7;
    private static final int NAV_ICON_SIZE = 16;
    private static final int NAV_BUTTON_HEIGHT = 38;
    private static final int HUD_BUTTON_BOTTOM_INSET = 14;
    private static final int WINDOW_INSET = 1;
    private static final int SIDEBAR_TINT = 0x2E0B0B0B;

    /**
     * Tab the next settings screen opens on. Deliberately static: it is session memory that outlives any one screen
     * instance, so reopening the settings returns to the page the player last used.
     */
    private static SettingsTabType lastTab = SettingsTabType.MODULES;

    /**
     * Chooses the tab the next settings screen opens on.
     *
     * @param tab the tab to open on
     */
    public static void rememberTab(SettingsTabType tab) {
        lastTab = tab;
    }

    private final BuildInfo buildInfo;
    private final HudManager hudManager;
    private final Settings settings;
    private final boolean fromHudEditor;
    private final SettingsState settingsState;
    private final ColorPickerController colorPicker;
    private final DropdownController dropdown;

    /**
     * Creates the settings screen.
     *
     * @param translator the active translations for the UI
     * @param buildInfo the running mod build
     * @param navigateToModule module whose detail page should open first, or {@code null} for the module grid
     * @param hudManager the HUD whose edit mode the shell toggles
     * @param settings the global settings shown by the settings tabs
     * @param context the shared screen services
     */
    public ModSettingsScreen(ScreenContext context, Translator translator, BuildInfo buildInfo, @Nullable Module navigateToModule,
                             HudManager hudManager, Settings settings) {
        super(context);
        this.translator = translator;
        this.hudManager = hudManager;
        this.settings = settings;
        this.colorPicker = new ColorPickerController(translator, textInput, stateStore, "color.picker.open");
        this.dropdown = new DropdownController(stateStore, "dropdown.open");
        this.buildInfo = buildInfo;
        this.fromHudEditor = screens.isOpen(HudEditorScreen.class);
        this.settingsState = new SettingsState(stateStore, navigateToModule, navigateToModule != null ? SettingsTabType.MODULES : lastTab);
    }

    @Override
    public String titleKey() {
        return "alumite.setting.shell.title";
    }

    @Override
    public Component title() {
        return ModBranding.modSettingsScreenTitle(titleKey(), buildInfo);
    }

    @Override
    protected UiNode composeContent() {
        UiState<Integer> revision = settingsState.revision();
        Runnable refresh = () -> revision.set(revision.get() + 1);
        SettingsLayout layout = new SettingsLayout(scale);
        SettingsTabContext context = new SettingsTabContext(stateStore, settingsState, layout, refresh, colorPicker, dropdown, translator, textInput, this.context.textService());
        SettingsTab tab = settingsState.tab().get().create(context, settings);

        PositionedNode<?> root = new PositionedNode<>().full();

        CardNode window = new PanelCard().size(layout.getWindowWidth(), layout.getWindowHeight());
        window.addChild(new SidebarTintNode());
        window.addChild(new DividerNode().left(SettingsLayout.SIDEBAR_WIDTH - SettingsLayout.DIVIDER_THICKNESS).top(0).bottom(0)
                .width(SettingsLayout.DIVIDER_THICKNESS));
        window.setContents(body -> {
            body.columnGap(0);
            body.addChild(buildBarRow(layout, tab));
            body.addChild(new DividerNode().fullWidth().height(SettingsLayout.DIVIDER_THICKNESS));
            PositionedNode<?> bodyRow = new PositionedNode<>().fullWidth()
                    .height(layout.getWindowHeight() - UiMetrics.BAR_HEIGHT - SettingsLayout.DIVIDER_THICKNESS)
                    .rowGap(0);
            bodyRow.addChild(buildSidebar());
            PositionedNode<?> main = new PositionedNode<>().width(layout.getMainWidth()).fullHeight();
            PositionedNode<?> contents = new PositionedNode<>()
                    .setKey(new PagePart(settingsState.tab().get(), settingsState.openModule().get(), "contents"))
                    .left(SettingsLayout.CONTENT_PADDING_X).right(SettingsLayout.CONTENT_PADDING_X)
                    .top(SettingsLayout.CONTENT_PADDING_Y);
            contents.columnGap(SettingsLayout.CELL_GAP_Y);
            tab.buildContents(contents);
            main.addChild(contents);
            bodyRow.addChild(main);
            body.addChild(bodyRow);
        });
        window.center();
        root.addChild(window);
        tab.addPopups(root);
        UiNode colorPickerPopup = colorPicker.popupOrNull();
        if (colorPickerPopup != null) {
            root.addChild(colorPickerPopup);
        }
        UiNode dropdownPopup = dropdown.popupOrNull(scale.screenWidth(), scale.screenHeight());
        if (dropdownPopup != null) {
            root.addChild(dropdownPopup);
        }
        return root;
    }

    @Override
    public void onEscape(Screens screens) {
        if (dropdown.isOpen()) {
            dropdown.close();
        }
        else if (colorPicker.isOpen()) {
            colorPicker.close();
        }
        else if (settingsState.moduleReset().get()) {
            settingsState.moduleReset().set(false);
        }
        else if (settingsState.settingsReset().get()) {
            settingsState.settingsReset().set(false);
        }
        else if (settingsState.profilePopupOpen()) {
            settingsState.closeProfilePopups();
        }
        else if (settingsState.tab().get() == SettingsTabType.MODULES && settingsState.openModule().get() != null) {
            settingsState.openModule().set(null);
        }
        else {
            closeShell();
        }
    }

    @Override
    public boolean dispatch(UiEvent event) {
        if (event instanceof UiEvent.KeyPress press && press.key() == Key.F && (press.modifiers() & Modifiers.CONTROL) != 0 && settingsState.tab().get() == SettingsTabType.MODULES) {
            stateStore.requestFocus(settingsState.openModule().get() == null ? ModuleGridTab.SEARCH_NODE_ID : ModuleDetailTab.SEARCH_NODE_ID);
            return true;
        }
        return super.dispatch(event);
    }

    /**
     * Builds the top row: the brand over the sidebar and the tab header over the main column. Both share one bar height
     * so the divider beneath them runs continuously.
     *
     * @param layout the window geometry
     * @param tab the tab whose header controls go in the main half of the bar
     * @return the bar row
     */
    private PositionedNode<?> buildBarRow(SettingsLayout layout, SettingsTab tab) {
        PositionedNode<?> barRow = new PositionedNode<>().fullWidth().height(UiMetrics.BAR_HEIGHT).rowGap(0);
        PositionedNode<?> brand = new PositionedNode<>().width(SettingsLayout.SIDEBAR_WIDTH).fullHeight();
        brand.addChild(new TextNode(() -> translator.translate(titleKey(), buildInfo.modVersion()))
                .setBold(true)
                .setTextSize(TextSize.BRAND)
                .setTextAlign(0f, 0.5f)
                .left(BRAND_INSET).right(BRAND_INSET)
                .height(SettingsLayout.CONTROL_HEIGHT)
                .alignY(0.5f));
        barRow.addChild(brand);
        PositionedNode<?> mainBar = new PositionedNode<>().width(layout.getMainWidth()).fullHeight();
        PositionedNode<?> header = new PositionedNode<>()
                .setKey(new PagePart(settingsState.tab().get(), settingsState.openModule().get(), "header"))
                .left(SettingsLayout.CONTENT_PADDING_X).right(SettingsLayout.CONTENT_PADDING_X + ScrollColumnNode.SCROLLBAR_RESERVE)
                .height(SettingsLayout.CONTROL_HEIGHT)
                .alignY(0.5f)
                .rowGap(IconSlot.ROW_GAP);
        tab.buildHeader(header);
        header.addChild(new IconSlot(new IconGhostButton(ModUiTextures.X, this::closeShell)));
        mainBar.addChild(header);
        barRow.addChild(mainBar);
        return barRow;
    }

    /**
     * Builds the sidebar column: the tab buttons at the top and the HUD layout button pinned to the bottom. The tint
     * and the vertical divider belong to the window, so this column paints nothing itself.
     *
     * @return the sidebar column
     */
    private PositionedNode<?> buildSidebar() {
        PositionedNode<?> sidebar = new PositionedNode<>().width(SettingsLayout.SIDEBAR_WIDTH).fullHeight();
        PositionedNode<?> rail = new PositionedNode<>().left(NAV_INSET).right(NAV_INSET).top(NAV_INSET).bottom(HUD_BUTTON_BOTTOM_INSET);
        rail.columnGap(NAV_GAP);
        for (SettingsTabType tab : SettingsTabType.values()) {
            rail.addChild(navButton(tab));
        }
        rail.addChild(new SpacerNode());
        ButtonNode hudEditor = new ButtonNode(() -> translator.translate("alumite.setting.shell.edit_hud_layout"))
                .setVariant(ButtonNode.ButtonVariant.GHOST)
                .setTextSize(TextSize.SMALL)
                .setOnPress(() -> leaveShell(() -> hudManager.setEditMode(true)));
        hudEditor.fullWidth().height(NAV_BUTTON_HEIGHT);
        rail.addChild(hudEditor);
        sidebar.addChild(rail);
        return sidebar;
    }

    private ButtonNode navButton(SettingsTabType tab) {
        ButtonNode button = new ButtonNode(() -> translator.translate(tab.getTitleKey()))
                .setLeftIcon(tab.getIcon().texture())
                .setIconSize(NAV_ICON_SIZE)
                .setVariant(() -> settingsState.tab().get() == tab ? ButtonNode.ButtonVariant.SELECTED : ButtonNode.ButtonVariant.GHOST)
                .setOnPress(() -> {
                    lastTab = tab;
                    settingsState.openModule().set(null);
                    settingsState.tab().set(tab);
                });
        button.fullWidth().height(NAV_BUTTON_HEIGHT);
        return button;
    }

    /**
     * Keys a part of the shown page, so one page's controls never take over the animations or scroll position of another's.
     */
    private record PagePart(SettingsTabType tab, @Nullable Module openModule, String part) {}

    /**
     * Paints the tint behind the sidebar column, from the top edge to the bottom edge of the window, so the brand row and
     * the navigation rail share one tone. The tint is inset from the window outline and rounded on the left only, so it
     * follows the window's rounded corners without poking past them.
     */
    private static class SidebarTintNode extends PositionedNode<SidebarTintNode> {

        /**
         * Positions the tint over the sidebar column inside the window outline, ending at the vertical divider.
         */
        SidebarTintNode() {
            left(WINDOW_INSET).top(WINDOW_INSET).bottom(WINDOW_INSET).width(SettingsLayout.SIDEBAR_WIDTH - WINDOW_INSET);
        }

        /**
         * Paints the tint with the left corners rounded to follow the window.
         *
         * @param renderFrame the active renderer
         * @param deltaSeconds seconds since the previous frame, unused by the tint
         */
        @Override
        protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
            renderFrame.fillRoundedRect(bounds().positionX(), bounds().positionY(), bounds().width(), bounds().height(),
                    UiMetrics.PANEL_RADIUS - WINDOW_INSET, SIDEBAR_TINT, RectCornerRoundMask.LEFT);
        }
    }

    private void closeShell() {
        leaveShell(() -> screens.close(this));
    }

    /**
     * Goes back to the screen this one was opened from, or runs the fallback when there is none.
     *
     * @param whenStandalone runs when the shell was opened on its own, outside the HUD editor
     */
    private void leaveShell(Runnable whenStandalone) {
        if (fromHudEditor) {
            hudManager.markEditModeActive();
            screens.close(this);
        }
        else {
            whenStandalone.run();
        }
    }
}
