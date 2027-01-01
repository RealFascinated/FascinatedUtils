package cc.fascinated.fascinatedutils.gui.screens.impl.settings;

import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingsLayout;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.state.SettingsState;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.GlobalSettingsTab;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.ModuleDetailTab;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.ModuleGridTab;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.ProfilesTab;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.SettingsTab;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.SettingsTabContext;
import cc.fascinated.fascinatedutils.platform.input.key.Modifiers;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.components.IconGhostButton;
import cc.fascinated.fascinatedutils.gui.components.ColorPickerController;
import cc.fascinated.fascinatedutils.gui.components.PanelCard;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.UiScreen;
import cc.fascinated.fascinatedutils.platform.gui.screen.Screens;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import net.kyori.adventure.text.Component;
import cc.fascinated.fascinatedutils.client.branding.ModBranding;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.gui.screens.impl.hudeditor.HudEditorScreen;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import org.jspecify.annotations.Nullable;

/**
 * Mod settings shell: a sidebar of tabs around a module grid with per-module detail pages, a profile manager and the
 * global settings registry. Each page is a {@link SettingsTab}; this screen only owns the window, the sidebar and the
 * header chrome.
 */
public class ModSettingsScreen extends UiScreen {
    private final Translator translator;

    public static final String TAB_MODULES = "modules";
    public static final String TAB_PROFILES = "profiles";
    public static final String TAB_SETTINGS = "settings";

    private static final int SIDEBAR_PADDING = UiMetrics.SPACE_SM;
    private static final int WORLD_SCRIM = 0x4D080710;

    /**
     * Tab the next settings screen opens on. Deliberately static: it is session memory that outlives any one screen
     * instance, so reopening the settings returns to the page the player last used.
     */
    private static String lastTabKey = TAB_MODULES;

    /**
     * Chooses the tab the next settings screen opens on.
     *
     * @param tabKey one of {@link #TAB_MODULES}, {@link #TAB_PROFILES} or {@link #TAB_SETTINGS}
     */
    public static void rememberTab(String tabKey) {
        lastTabKey = tabKey;
    }

    private final BuildInfo buildInfo;
    private final HudManager hudManager;
    private final Settings settings;
    private final boolean fromHudEditor;
    private final SettingsState settingsState;
    private final ColorPickerController colorPicker;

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
        this.buildInfo = buildInfo;
        this.fromHudEditor = screens.isOpen(HudEditorScreen.class);
        this.settingsState = new SettingsState(stateStore, navigateToModule, navigateToModule != null ? TAB_MODULES : lastTabKey);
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
        SettingsTabContext context = new SettingsTabContext(stateStore, settingsState, layout, refresh, colorPicker, translator, textInput, this.context.textService());
        SettingsTab tab = currentTab(context);

        PositionedNode<?> root = new PositionedNode<>().full();
        root.addChild(new RectNode().setFillArgb(WORLD_SCRIM).full());

        CardNode window = new PanelCard().size(layout.getWindowWidth(), layout.getWindowHeight());
        window.setContents(body -> {
            body.margin(SettingsLayout.WINDOW_PADDING);
            body.rowGap(SettingsLayout.WINDOW_PADDING);
            body.addChild(buildSidebar());
            PositionedNode<?> main = new PositionedNode<>().width(layout.getMainWidth()).height(layout.getWindowHeight() - 2 * SettingsLayout.WINDOW_PADDING);
            main.columnGap(SettingsLayout.GAP);
            PositionedNode<?> header = new PositionedNode<>().fullWidth().height(SettingsLayout.CONTROL_HEIGHT).rowGap(SettingsLayout.GAP);
            tab.buildHeader(header);
            header.addChild(new IconGhostButton(translator, ModUiTextures.CLOSE, "alumite.common.close", this::closeShell).size(SettingsLayout.CONTROL_HEIGHT, SettingsLayout.CONTROL_HEIGHT));
            main.addChild(header);
            PositionedNode<?> contents = new PositionedNode<>().fullWidth().height(layout.getContentHeight());
            contents.columnGap(SettingsLayout.GAP);
            main.addChild(contents);
            body.addChild(main);
            tab.buildContents(contents);
        });
        window.center();
        root.addChild(window);
        tab.addPopups(root);
        UiNode colorPickerPopup = colorPicker.popupOrNull();
        if (colorPickerPopup != null) {
            root.addChild(colorPickerPopup);
        }
        return root;
    }

    private SettingsTab currentTab(SettingsTabContext context) {
        return switch (settingsState.tab().get()) {
            case TAB_PROFILES -> new ProfilesTab(context, translator);
            case TAB_SETTINGS -> new GlobalSettingsTab(context, translator, settings);
            default -> {
                Module module = settingsState.openModule().get();
                yield module != null ? new ModuleDetailTab(context, translator, module) : new ModuleGridTab(context, translator, settings);
            }
        };
    }

    @Override
    public void onEscape(Screens screens) {
        if (colorPicker.isOpen()) {
            colorPicker.close();
        }
        else if (settingsState.moduleReset().get()) {
            settingsState.moduleReset().set(false);
        }
        else if (settingsState.profilePopupOpen()) {
            settingsState.closeProfilePopups();
        }
        else if (settingsState.tab().get().equals(TAB_MODULES) && settingsState.openModule().get() != null) {
            settingsState.openModule().set(null);
        }
        else {
            closeShell();
        }
    }

    @Override
    public boolean dispatch(UiEvent event) {
        if (event instanceof UiEvent.KeyPress press && press.key() == Key.F && (press.modifiers() & Modifiers.CONTROL) != 0 && settingsState.tab().get().equals(TAB_MODULES)) {
            stateStore.requestFocus(settingsState.openModule().get() == null ? ModuleGridTab.SEARCH_NODE_ID : ModuleDetailTab.SEARCH_NODE_ID);
            return true;
        }
        return super.dispatch(event);
    }

    private PositionedNode<?> buildSidebar() {
        CardNode sidebar = new CardNode().width(SettingsLayout.SIDEBAR_WIDTH).fullHeight();
        sidebar.setFillResolver(UiTheme::inputFill);
        sidebar.setNoBorder();
        sidebar.setContents(rail -> {
            rail.left(SIDEBAR_PADDING).right(SIDEBAR_PADDING).top(0).bottom(SIDEBAR_PADDING);
            rail.columnGap(UiMetrics.SPACE_XS);
            rail.addChild(new TextNode(() -> translator.translate(titleKey(), buildInfo.modVersion()))
                    .setBold(true)
                    .setTextAlign(0f, 0.5f)
                    .fullWidth()
                    .height(SettingsLayout.CONTROL_HEIGHT));
            // Zero-height row adds one more gap so the first nav item lines up with the content below the header.
            rail.addChild(new PositionedNode<>().fullWidth().height(0));
            rail.addChild(navButton("alumite.setting.shell.tab_modules", TAB_MODULES, ModUiTextures.SUNNY.texture()));
            rail.addChild(navButton("alumite.setting.shell.tab_profiles", TAB_PROFILES, ModUiTextures.EDIT.texture()));
            rail.addChild(navButton("alumite.setting.shell.tab_settings", TAB_SETTINGS, ModUiTextures.SETTINGS.texture()));
        });
        ButtonNode hudEditor = new ButtonNode(() -> translator.translate("alumite.setting.shell.edit_hud_layout"))
                .setVariant(ButtonNode.ButtonVariant.DEFAULT)
                .setOnPress(() -> leaveShell(() -> hudManager.setEditMode(true)));
        hudEditor.left(SIDEBAR_PADDING).right(SIDEBAR_PADDING).bottom(SIDEBAR_PADDING).height(SettingsLayout.CONTROL_HEIGHT);
        sidebar.addChild(hudEditor);
        return sidebar;
    }

    private ButtonNode navButton(String translationKey, String tabKey, TextureRef icon) {
        ButtonNode button = new ButtonNode(() -> translator.translate(translationKey))
                .setLeftIcon(icon)
                .setVariant(() -> settingsState.tab().get().equals(tabKey) ? ButtonNode.ButtonVariant.PRIMARY : ButtonNode.ButtonVariant.GHOST)
                .setOnPress(() -> {
                    lastTabKey = tabKey;
                    settingsState.openModule().set(null);
                    settingsState.tab().set(tabKey);
                });
        button.fullWidth().height(SettingsLayout.CONTROL_HEIGHT);
        return button;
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
