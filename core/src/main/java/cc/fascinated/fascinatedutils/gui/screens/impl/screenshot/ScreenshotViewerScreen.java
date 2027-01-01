package cc.fascinated.fascinatedutils.gui.screens.impl.screenshot;

import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.common.util.ByteUtils;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.layout.node.StackNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.popup.ConfirmPopupNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.PanelNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.node.display.media.TextureNode;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.UiScreen;
import cc.fascinated.fascinatedutils.platform.gui.screen.Screens;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.systems.screenshot.Screenshot;
import cc.fascinated.fascinatedutils.systems.screenshot.ScreenshotManager;

import java.util.List;

public class ScreenshotViewerScreen extends UiScreen {
    private final Translator translator;

    private static final int BUTTON_HEIGHT = UiMetrics.COMPACT_CONTROL_HEIGHT;
    private static final int BAR_HEIGHT = BUTTON_HEIGHT + 2 * UiMetrics.SPACE_XS;
    // Line height of body text, so each info line fits its text without clipping.
    private static final int INFO_LINE_HEIGHT = 16;
    private static final int PADDING = 24;
    private static final int TOP_HEIGHT = 42;
    private static final int NAV_BUTTON_WIDTH = 40;
    private static final int TEXTURE_MAX_HEIGHT = 4096;

    private final int initialIndex;

    /**
     * Creates the viewer.
     *
     * @param initialIndex index of the screenshot to show first
     * @param context the shared screen services
     * @param translator the active translations for the UI
     */
    public ScreenshotViewerScreen(ScreenContext context, Translator translator, int initialIndex) {
        super(context);
        this.translator = translator;
        this.initialIndex = initialIndex;
    }

    @Override
    public String titleKey() {
        return "alumite.screenshot.viewer.title";
    }

    @Override
    public void tick() {
        if (ScreenshotManager.getScreenshots().isEmpty()) {
            screens.close(this);
        }
    }

    private UiState<Integer> indexState() {
        return stateStore.state("index", initialIndex);
    }

    /**
     * Current index clamped into the screenshot list, so deletions never leave the viewer past the end.
     */
    private int currentIndex() {
        return Math.clamp(indexState().get(), 0, Math.max(0, ScreenshotManager.getScreenshots().size() - 1));
    }

    @Override
    protected UiNode composeContent() {
        List<Screenshot> screenshots = ScreenshotManager.getScreenshots();
        if (screenshots.isEmpty()) {
            return new PositionedNode<>().full();
        }

        UiState<Boolean> confirmDelete = stateStore.state("confirmDelete", false);

        int index = currentIndex();
        Screenshot screenshot = screenshots.get(index);
        PositionedNode<?> topInfo = new PositionedNode<>()
                .fullWidth()
                .top(0)
                .height(TOP_HEIGHT);
        topInfo.addChild(new TextNode(() -> "%s (%s)".formatted(screenshot.getName(), ByteUtils.formatBytes(screenshot.getSize(), 2)))
                .fullWidth()
                .top(4)
                .height(INFO_LINE_HEIGHT)
                .setTextAlign(0.5f, 0.5f));
        topInfo.addChild(new TextNode(() -> (currentIndex() + 1) + " / " + ScreenshotManager.getScreenshots().size())
                .fullWidth()
                .top(4 + INFO_LINE_HEIGHT)
                .height(INFO_LINE_HEIGHT)
                .setTextAlign(0.5f, 0.5f));

        // Screenshot image
        PositionedNode<?> imageArea = new PositionedNode<>()
                .left(PADDING)
                .right(PADDING)
                .top(TOP_HEIGHT + PADDING)
                .bottom(BAR_HEIGHT + PADDING);
        imageArea.addChild(new TextureNode()
                .setLoadedTextureSupplier(() -> screenshot.getTexture(TEXTURE_MAX_HEIGHT))
                .setCornerRadius(4)
                .setShowLoader(true)
                .setFit(TextureNode.FitMode.CONTAIN)
                .full());

        // Bottom bar
        PositionedNode<?> barRow = new PositionedNode<>()
                .left(PADDING)
                .right(PADDING)
                .topRel(0.5f, 0, 0.5f)
                .height(BUTTON_HEIGHT)
                .rowGap(4);
        barRow.addChild(new ButtonNode(() -> translator.translate("alumite.screenshot.viewer.back"))
                .height(BUTTON_HEIGHT)
                .setLeftIcon(ModUiTextures.ARROW_LEFT.texture())
                .setOnPress(() -> screens.close(this))
                );
        barRow.addChild(new ButtonNode(() -> translator.translate("alumite.screenshot.viewer.copy"))
                .height(BUTTON_HEIGHT)
                .setLeftIcon(ModUiTextures.COPY.texture())
                .setOnPress(() -> screenshot.copyToClipboard(translator, context.toasts()))
                );
        barRow.addChild(new ButtonNode(() -> translator.translate("alumite.screenshot.viewer.delete"))
                .height(BUTTON_HEIGHT)
                .setLeftIcon(ModUiTextures.TRASH.texture())
                .setVariant(ButtonNode.ButtonVariant.DANGER)
                .setOnPress(() -> confirmDelete.set(true))
                );

        barRow.addChild(new SpacerNode());

        barRow.addChild(new ButtonNode()
                .height(BUTTON_HEIGHT).width(NAV_BUTTON_WIDTH)
                .setIconCenter(ModUiTextures.CHEVRON_LEFT.texture())
                .setDisabled(() -> !canNavigate(-1))
                .setOnPress(() -> navigate(-1))
                .setTooltip(() -> translator.translate("alumite.screenshot.viewer.previous"))
                );
        barRow.addChild(new ButtonNode()
                .height(BUTTON_HEIGHT).width(NAV_BUTTON_WIDTH)
                .setIconCenter(ModUiTextures.CHEVRON_RIGHT.texture())
                .setDisabled(() -> !canNavigate(1))
                .setOnPress(() -> navigate(1))
                .setTooltip(() -> translator.translate("alumite.screenshot.viewer.next"))
                );

        PanelNode bottomBar = new PanelNode()
                .fullWidth().bottom(0).height(BAR_HEIGHT);
        bottomBar.addChild(barRow);

        StackNode root = new StackNode();
        root.addChild(new RectNode().full().setFillResolver(UiTheme::popupBackdropFill));
        root.addChild(topInfo);
        root.addChild(imageArea);
        root.addChild(bottomBar);

        if (confirmDelete.get()) {
            root.addChild(new ConfirmPopupNode(translator)
                    .setTitle(translator.translate("alumite.screenshot.delete_popup.title"))
                    .setDescription(translator.translate("alumite.screenshot.delete_popup.message_fmt", screenshot.getName()))
                    .setConfirmLabel(translator.translate("alumite.screenshot.delete_popup.confirm"))
                    .setDestructive()
                    .setOnCancel(() -> confirmDelete.set(false))
                    .setOnConfirm(() -> {
                        confirmDelete.set(false);
                        deleteScreenshot(screenshot);
                    }));
        }

        return root;
    }

    private boolean canNavigate(int delta) {
        int next = currentIndex() + delta;
        return next >= 0 && next < ScreenshotManager.getScreenshots().size();
    }

    private void navigate(int delta) {
        if (canNavigate(delta)) {
            indexState().set(currentIndex() + delta);
        }
    }

    private void deleteScreenshot(Screenshot screenshot) {
        ScreenshotManager.delete(screenshot);
        if (ScreenshotManager.getScreenshots().isEmpty()) {
            screens.close(this);
        }
    }

    @Override
    public void onEscape(Screens screens) {
        UiState<Boolean> confirmDelete = stateStore.state("confirmDelete", false);
        if (confirmDelete.get()) {
            confirmDelete.set(false);
        }
        else {
            screens.close(this);
        }
    }

    /**
     * Routes arrow keys to screenshot navigation unless the delete popup is open.
     * Navigating while the popup is open would rebuild it around a different screenshot.
     *
     * @param event the input event to dispatch
     * @return true when the event was consumed
     */
    @Override
    public boolean dispatch(UiEvent event) {
        if (event instanceof UiEvent.KeyPress press && !stateStore.state("confirmDelete", false).get()) {
            if (press.key() == Key.LEFT) {
                navigate(-1);
                return true;
            }
            if (press.key() == Key.RIGHT) {
                navigate(1);
                return true;
            }
        }
        return super.dispatch(event);
    }
}
