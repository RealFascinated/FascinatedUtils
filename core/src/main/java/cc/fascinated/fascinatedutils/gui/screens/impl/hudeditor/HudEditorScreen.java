package cc.fascinated.fascinatedutils.gui.screens.impl.hudeditor;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.anim.FadeInAnim;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.AlphaNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.UiScreen;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.ModSettingsScreen;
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
 * drag state lives in {@link HudEditorPointerSession}.
 */
public class HudEditorScreen extends UiScreen {
    private final Translator translator;

    private static final int SNAP_GUIDE_COLOR = UiColor.argb("#b3913de2");
    private static final int SNAP_GUIDE_CENTER_COLOR = UiColor.argb("#ffe0c84a");
    private static final int BRANDING_WIDTH = 280;
    private static final int BRANDING_PADDING = UiMetrics.SPACE_MD;
    private static final int BRANDING_GAP = UiMetrics.SPACE_SM;
    private static final int BRANDING_HEIGHT = 2 * BRANDING_PADDING + 10 + 10 + UiMetrics.CONTROL_HEIGHT + 2 * BRANDING_GAP;
    private static final int TITLE_HEIGHT = 10;
    private static final int MODS_BUTTON_HEIGHT = UiMetrics.CONTROL_HEIGHT;
    private static final int CLOSE_EDITOR_SIZE = UiMetrics.CONTROL_HEIGHT;
    private static final int CORNER_MARGIN = 5;
    private static final int LABEL_HEIGHT = 10;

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
    }

    @Override
    public String titleKey() {
        return "alumite.setting.hud_editor.title";
    }

    @Override
    public void onOpen() {
        hudManager.markEditModeActive();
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

    @Override
    public boolean retainsPreviousScreen() {
        return false;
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
                    () -> screens.open(new ModSettingsScreen(context, translator, buildInfo, panel.hudSettingsNavigationTarget(), hudManager, settings)), () -> actionOwner, panel == pointerSession.selected()).setNodeId("hud-panel-" + panel.getId()));
        }
        root.addChild(layer);

        addSnapGuides(root, canvasWidth, canvasHeight);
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

    private UiNode composeBranding() {
        AlphaNode branding = new AlphaNode(() -> brandingAnim.progress().value());
        branding.size(BRANDING_WIDTH, BRANDING_HEIGHT).center();
        CardNode card = new CardNode().full();
        card.setFillResolver(UiTheme::panelFill);
        card.setBorderResolver(UiTheme::borderSubtle);
        card.setContents(contents -> {
            contents.margin(BRANDING_PADDING);
            contents.columnGap(BRANDING_GAP);
            contents.addChild(new TextNode(() -> translator.translate("alumite.setting.hud_editor.branding.title"))
                    .setBold(true)
                    .setTextAlign(0.5f, 0.5f)
                    .fullWidth()
                    .height(TITLE_HEIGHT));
            contents.addChild(new TextNode(() -> translator.translate("alumite.setting.hud_editor.branding.hint"))
                    .setColorResolver(UiTheme::textMuted)
                    .setTextAlign(0.5f, 0.5f)
                    .fullWidth()
                    .height(LABEL_HEIGHT));
            ButtonNode modsButton = new ButtonNode(() -> translator.translate("alumite.setting.hud_editor.branding.mods_button"))
                    .setVariant(ButtonNode.ButtonVariant.PRIMARY)
                    .setOnPress(() -> screens.open(new ModSettingsScreen(context, translator, buildInfo, null, hudManager, settings)));
            modsButton.fullWidth().height(MODS_BUTTON_HEIGHT);
            contents.addChild(modsButton);
        });
        branding.addChild(card);
        return branding;
    }

    private UiNode composeCloseButton() {
        ButtonNode closeButton = new ButtonNode()
                .setIconCenter(ModUiTextures.CLOSE.texture())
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
        return super.dispatch(event);
    }

    @Override
    public void onClose() {
        pointerSession.clearSnapGuides();
        hudManager.clearEditModeAfterEditorRemoved();
    }
}
