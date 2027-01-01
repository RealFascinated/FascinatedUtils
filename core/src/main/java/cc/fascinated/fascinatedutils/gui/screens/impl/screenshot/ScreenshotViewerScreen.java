package cc.fascinated.fascinatedutils.gui.screens.impl.screenshot;

import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.node.display.text.ParagraphNode;
import cc.fascinated.fascinatedutils.gui.components.PanelCard;
import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.CloseButton;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.common.util.ByteUtils;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.popup.ConfirmPopupNode;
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
        ScreenshotSheet root = new ScreenshotSheet(header -> buildHeader(header, screenshot, confirmDelete));

        PositionedNode<?> imageArea = new PositionedNode<>()
                .left(PanelCard.INSET)
                .right(PanelCard.INSET)
                .top(ScreenshotSheet.CONTENT_TOP + PanelCard.INSET)
                .bottom(PanelCard.INSET);
        imageArea.addChild(new TextureNode()
                .setLoadedTextureSupplier(() -> screenshot.getTexture(TEXTURE_MAX_HEIGHT))
                .setCornerRadius(4)
                .setShowLoader(true)
                .setFit(TextureNode.FitMode.CONTAIN)
                .full());
        root.addChild(imageArea);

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

    private void buildHeader(PositionedNode<?> header, Screenshot screenshot, UiState<Boolean> confirmDelete) {
        // The title takes the width the buttons leave over, so a long name is cut with an ellipsis instead of overlapping them.
        PositionedNode<?> titleColumn = new PositionedNode<>()
                .fullWidth().alignY(0.5f)
                .columnGap(0);
        titleColumn.addChild(new ParagraphNode(screenshot::getName)
                .setBold(true)
                .setTextSize(TextSize.TITLE)
                .setMaxLines(1)
                .fullWidth());
        titleColumn.addChild(new ParagraphNode(() -> "%s  ·  %d / %d".formatted(ByteUtils.formatBytes(screenshot.getSize(), 2),
                        currentIndex() + 1, ScreenshotManager.getScreenshots().size()))
                .setColorResolver(UiTheme::textMuted)
                .setTextSize(TextSize.SMALL)
                .setMaxLines(1)
                .fullWidth());
        SpacerNode titleSlot = new SpacerNode();
        titleSlot.addChild(titleColumn);
        header.addChild(titleSlot);

        header.addChild(new IconSlot(navigationButton(ModUiTextures.CHEVRON_LEFT, "alumite.screenshot.viewer.previous", -1)));
        header.addChild(new IconSlot(navigationButton(ModUiTextures.CHEVRON_RIGHT, "alumite.screenshot.viewer.next", 1)));
        header.addChild(new ButtonNode(() -> translator.translate("alumite.screenshot.viewer.copy"))
                .height(UiMetrics.CONTROL_HEIGHT)
                .setLeftIcon(ModUiTextures.COPY.texture())
                .setOnPress(() -> screenshot.copyToClipboard(translator, context.toasts()))
                .alignY(0.5f));
        header.addChild(new ButtonNode(() -> translator.translate("alumite.screenshot.viewer.delete"))
                .height(UiMetrics.CONTROL_HEIGHT)
                .setLeftIcon(ModUiTextures.TRASH.texture())
                .setVariant(ButtonNode.ButtonVariant.DANGER)
                .setOnPress(() -> confirmDelete.set(true))
                .alignY(0.5f));
        header.addChild(new IconSlot(new CloseButton(translator, () -> screens.close(this))));
    }

    private ButtonNode navigationButton(ModUiTextures icon, String tooltipKey, int delta) {
        return new ButtonNode()
                .setIconCenter(icon.texture())
                .setDisabled(() -> !canNavigate(delta))
                .setOnPress(() -> navigate(delta))
                .setTooltip(() -> translator.translate(tooltipKey));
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
