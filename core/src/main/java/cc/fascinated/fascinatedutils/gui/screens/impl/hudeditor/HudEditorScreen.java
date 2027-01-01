package cc.fascinated.fascinatedutils.gui.screens.impl.hudeditor;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.anim.FadeInAnim;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiHost;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.AlphaNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.node.display.media.TextureNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.UiScreen;
import cc.fascinated.fascinatedutils.platform.gui.screen.WindowMetrics;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.ModSettingsScreen;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiColor;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.systems.hud.layout.HudLayoutCanvas;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.hud.layout.HudPanelMerger;
import cc.fascinated.fascinatedutils.systems.hud.node.HudLayerNode;
import cc.fascinated.fascinatedutils.systems.hud.node.HudPanelNode;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Full-screen HUD layout editor built from nodes: one {@link HudEditorPanelNode} per visible panel plus the branding,
 * snap guide and close chrome. The tree is recomposed every frame, so the panel previews are the same live node subtrees the game
 * draws (animation, merged corners and which panel owns the action buttons follow the frame clock and the pointer);
 * drag state lives in {@link HudEditorPointerSession}. The branding, close button and version labels have their own host on
 * the screen canvas, so they match the other mod screens and ignore the HUD scale setting.
 */
public class HudEditorScreen extends UiScreen {
    private final Translator translator;

    private static final int SNAP_GUIDE_COLOR = UiColor.argb("#80ffffff");
    private static final int SNAP_GUIDE_CENTER_COLOR = UiColor.argb("#ffe0c84a");
    private static final int BRANDING_WIDTH = 280;
    private static final int BRANDING_HEIGHT = 58;
    private static final int BRANDING_PADDING_LEFT = 16;
    private static final int BRANDING_PADDING_RIGHT = 10;
    private static final int BRANDING_GAP = 14;
    private static final int BRANDING_ICON_SIZE = 20;
    private static final int BRANDING_TEXT_GAP = 2;
    private static final int BRANDING_BUTTON_HEIGHT = 36;
    private static final int BRANDING_BUTTON_PADDING = 14;
    private static final int TITLE_HEIGHT = 16;
    private static final int CLOSE_EDITOR_SIZE = UiMetrics.CONTROL_HEIGHT;
    private static final int CORNER_MARGIN = 5;
    private static final int LABEL_HEIGHT = 16;

    private final UiHost chromeHost = new UiHost();
    private final HudManager hudManager;
    private final UiScale uiScale;
    private final Settings settings;
    private final HudEditorPointerSession pointerSession;
    private final HudPanelMerger panelMerger;
    private final FadeInAnim screenAnim = new FadeInAnim(200f);
    private final FadeInAnim brandingAnim = new FadeInAnim(450f);
    private float deltaSeconds;
    private HudPanel actionOwner;

    private final BuildInfo buildInfo;
    private final BooleanSupplier updateAvailable;
    private final boolean fromSettings;

    /**
     * Creates the HUD editor over the panels of the given HUD.
     *
     * @param context         the screen host the editor and its mod settings screens open on
     * @param translator      the translator for editor text
     * @param buildInfo       the mod build details shown by the settings screen
     * @param updateAvailable reports whether a newer Alumite release is available
     * @param hudManager      the HUD whose panels the editor lays out
     * @param uiScale         the canvas scale the editor lays panels out on
     * @param settings        the global settings, which decide whether panels merge
     */
    public HudEditorScreen(ScreenContext context, Translator translator, BuildInfo buildInfo, BooleanSupplier updateAvailable,
                           HudManager hudManager, UiScale uiScale, Settings settings) {
        super(context);
        this.hudManager = hudManager;
        this.uiScale = uiScale;
        this.settings = settings;
        this.pointerSession = new HudEditorPointerSession(hudManager, uiScale);
        this.panelMerger = new HudPanelMerger(settings);
        this.translator = translator;
        this.buildInfo = buildInfo;
        this.updateAvailable = updateAvailable;
        this.fromSettings = screens.isOpen(ModSettingsScreen.class);
    }

    @Override
    public String titleKey() {
        return "alumite.setting.hud_editor.title";
    }

    @Override
    public void onOpen() {
        hudManager.markEditModeActive();
        chromeHost.setComposer(stateStore -> composeChrome());
        chromeHost.setRecomposeEveryFrame(true);
    }

    @Override
    public void render(AlumiteGuiRenderer renderer, float deltaSeconds) {
        this.deltaSeconds = Math.clamp(deltaSeconds, 0f, 1f);
        screenAnim.tick(this.deltaSeconds);
        screenAnim.show();
        brandingAnim.tick(this.deltaSeconds);
        if (!pointerSession.interacting() && screenAnim.progress().value() >= 0.80f) {
            brandingAnim.show();
        }
        else {
            brandingAnim.hide();
        }
        actionOwner = findActionOwner(HudEditorChrome.visibleLayoutWidgets(hudManager.getWidgets()));
        super.render(renderer, deltaSeconds);
        renderChrome(renderer);
    }

    private void renderChrome(AlumiteGuiRenderer renderer) {
        float width = scale.screenWidth();
        float height = scale.screenHeight();
        WindowMetrics window = scale.getWindow();
        renderer.beginFrame(width, height, window.guiScaledWidth(), window.guiScaledHeight());
        chromeHost.layout(0, 0, Math.round(width), Math.round(height), renderer);
        chromeHost.dispatch(new UiEvent.PointerMove(scale.screenPointerX(), scale.screenPointerY()));
        chromeHost.render(renderer, deltaSeconds);
        renderer.endFrame();
    }

    /**
     * Picks the panel that shows the settings and close buttons: the selected panel while the pointer is in its action
     * zone, otherwise the topmost panel under the pointer's action zone, otherwise the selected panel.
     *
     * @param panels the visible panels in draw order
     * @return the owning panel, or null when there is none
     */
    private HudPanel findActionOwner(List<HudPanel> panels) {
        float pointerX = scale.uiPointerX();
        float pointerY = scale.uiPointerY();
        HudPanel selectedPanel = pointerSession.selected();
        boolean selectedVisible = selectedPanel != null && panels.contains(selectedPanel);
        if (selectedVisible && HudEditorChrome.isInActionZone(selectedPanel, pointerX, pointerY)) {
            return selectedPanel;
        }
        for (int index = panels.size() - 1; index >= 0; index--) {
            if (HudEditorChrome.isInActionZone(panels.get(index), pointerX, pointerY)) {
                return panels.get(index);
            }
        }
        return selectedVisible ? selectedPanel : null;
    }

    @Override
    protected boolean recomposesEveryFrame() {
        return true;
    }

    /**
     * Returns to the mod settings when the editor was opened from there. From anywhere else, closing it returns to the game.
     *
     * @return whether the editor was opened from the mod settings
     */
    @Override
    public boolean retainsPreviousScreen() {
        return fromSettings;
    }

    @Override
    public boolean usesHudCanvas() {
        return true;
    }

    @Override
    protected UiNode composeContent() {
        int canvasWidth = Math.round(HudLayoutCanvas.width(uiScale));
        int canvasHeight = Math.round(HudLayoutCanvas.height(uiScale));
        PositionedNode<?> root = new PositionedNode<>().full();
        root.addChild(new HudEditorBackdropNode(pointerSession));
        if (pointerSession.dragging() != null) {
            root.addChild(new HudEditorCrosshairNode());
        }

        List<HudPanel> panels = HudEditorChrome.visibleLayoutWidgets(hudManager.getWidgets());
        HudLayerNode layer = new HudLayerNode(panelMerger);
        for (HudPanel panel : panels) {
            boolean repositionFromAnchor = panel != pointerSession.dragging() && panel != pointerSession.scalingWidget();
            HudPanelNode panelNode = panel.composeNode(deltaSeconds, true, repositionFromAnchor, canvasWidth, canvasHeight);
            layer.addChild(new HudEditorPanelNode(translator, uiScale, panel, panelNode, pointerSession,
                    () -> screens.open(new ModSettingsScreen(context, translator, buildInfo, panel.hudHostModule(), hudManager, settings)), () -> actionOwner, panel == pointerSession.selected()).setNodeId("hud-panel-" + panel.getId()));
        }
        root.addChild(layer);

        addSnapGuides(root, canvasWidth, canvasHeight);
        return root;
    }

    private UiNode composeChrome() {
        PositionedNode<?> root = new PositionedNode<>().full();
        root.addChild(composeBranding());
        root.addChild(composeCloseButton());
        root.addChild(composeVersionLabels());
        return root;
    }

    private void addSnapGuides(PositionedNode<?> root, int canvasWidth, int canvasHeight) {
        if (Float.isFinite(pointerSession.snapGuideX())) {
            int guideX = Math.round(Math.clamp(pointerSession.snapGuideX(), 0f, canvasWidth));
            root.addChild(new RectNode()
                    .setFillArgb(pointerSession.snapGuideXIsCenter() ? SNAP_GUIDE_CENTER_COLOR : SNAP_GUIDE_COLOR)
                    .left(guideX).top(0).size(1, canvasHeight));
        }
        if (Float.isFinite(pointerSession.snapGuideY())) {
            int guideY = Math.round(Math.clamp(pointerSession.snapGuideY(), 0f, canvasHeight));
            root.addChild(new RectNode()
                    .setFillArgb(pointerSession.snapGuideYIsCenter() ? SNAP_GUIDE_CENTER_COLOR : SNAP_GUIDE_COLOR)
                    .left(0).top(guideY).size(canvasWidth, 1));
        }
    }

    /**
     * Builds the slim branding bar centred on the screen: move icon, the editor title above its hint, and the Mods
     * button. The bar and its button size themselves to their content, so the width follows the text.
     *
     * @return the branding node, faded in with the branding animation
     */
    private UiNode composeBranding() {
        // A one-child row sized to its content, so the centred bar gets the bar's measured size and takes no input otherwise.
        AlphaNode branding = new AlphaNode(() -> brandingAnim.progress().value());
        branding.rowGap(0).center();

        RectNode bar = new RectNode()
                .setFillResolver(UiTheme::panelFill)
                .setBorderResolver(UiTheme::panelBorder)
                .setCornerRadius(UiMetrics.PANEL_RADIUS)
                .setBackdrop(true)
                .height(BRANDING_HEIGHT)
                .rowGap(BRANDING_GAP);
        bar.addChild(new TextureNode()
                .setTexture(ModUiTextures.ARROWS_MOVE.texture())
                .setTintResolver(UiTheme::textPrimary)
                .size(BRANDING_ICON_SIZE)
                .left(BRANDING_PADDING_LEFT)
                .alignY(0.5f));

        PositionedNode<?> titleColumn = new PositionedNode<>().columnGap(BRANDING_TEXT_GAP).alignY(0.5f);
        titleColumn.addChild(new TextNode(() -> translator.translate("alumite.setting.hud_editor.title"))
                .setBold(true)
                .height(TITLE_HEIGHT));
        titleColumn.addChild(new TextNode(() -> translator.translate("alumite.setting.hud_editor.branding.hint"))
                .setColorResolver(UiTheme::textMuted)
                .setTextSize(TextSize.SMALL)
                .height(LABEL_HEIGHT));
        bar.addChild(titleColumn);

        ButtonNode modsButton = new ButtonNode(() -> translator.translate("alumite.setting.hud_editor.branding.mods_button"))
                .setRightIcon(ModUiTextures.CHEVRON_RIGHT.texture())
                .setHorizontalPadding(BRANDING_BUTTON_PADDING)
                .setOnPress(() -> screens.open(new ModSettingsScreen(context, translator, buildInfo, null, hudManager, settings)));
        modsButton.height(BRANDING_BUTTON_HEIGHT).right(BRANDING_PADDING_RIGHT).alignY(0.5f);
        bar.addChild(modsButton);

        branding.addChild(bar);
        return branding;
    }

    private UiNode composeCloseButton() {
        ButtonNode closeButton = new ButtonNode()
                .setIconCenter(ModUiTextures.X.texture())
                .setIconSize(16)
                .setOnPress(() -> screens.close(this));
        closeButton.size(CLOSE_EDITOR_SIZE).right(CORNER_MARGIN).top(CORNER_MARGIN);
        return closeButton;
    }

    private UiNode composeVersionLabels() {
        boolean hasUpdate = updateAvailable.getAsBoolean();
        int lineCount = hasUpdate ? 2 : 1;
        PositionedNode<?> labels = new PositionedNode<>()
                .left(CORNER_MARGIN).bottom(CORNER_MARGIN)
                .size(BRANDING_WIDTH, LABEL_HEIGHT * lineCount)
                .columnGap(0);
        if (hasUpdate) {
            labels.addChild(new TextNode(() -> translator.translate("alumite.setting.hud_editor.branding.update_available"))
                    .setColorArgb(0xFF55FF55).setTextAlign(0f, 0.5f).fullWidth().height(LABEL_HEIGHT));
        }
        labels.addChild(new TextNode(() -> translator.translate("alumite.setting.hud_editor.branding.version_label", buildInfo.minecraftVersion(), buildInfo.modVersion()))
                .setColorArgb(0x80FFFFFF).setTextAlign(0f, 0.5f).fullWidth().height(LABEL_HEIGHT));
        return labels;
    }

    @Override
    public boolean dispatch(UiEvent event) {
        if (event instanceof UiEvent.KeyPress press && pointerSession.nudgeSelected(press.key(), press.modifiers())) {
            return true;
        }
        return chromeHost.dispatch(onScreenCanvas(event)) || super.dispatch(event);
    }

    /**
     * Moves a pointer event from the HUD canvas, which the editor receives input on, to the screen canvas of the chrome.
     */
    private UiEvent onScreenCanvas(UiEvent event) {
        float ratio = scale.hudScale() / scale.screenScale();
        return switch (event) {
            case UiEvent.PointerMove move -> new UiEvent.PointerMove(move.pointerX() * ratio, move.pointerY() * ratio);
            case UiEvent.PointerPress press -> new UiEvent.PointerPress(press.pointerX() * ratio, press.pointerY() * ratio, press.button(), press.binding());
            case UiEvent.PointerRelease release -> new UiEvent.PointerRelease(release.pointerX() * ratio, release.pointerY() * ratio, release.button(), release.binding());
            case UiEvent.PointerScroll scroll -> new UiEvent.PointerScroll(scroll.pointerX() * ratio, scroll.pointerY() * ratio, scroll.delta());
            default -> event;
        };
    }

    @Override
    public void onClose() {
        chromeHost.suspend();
        pointerSession.clearSnapGuides();
        hudManager.clearEditModeAfterEditorRemoved();
    }
}
