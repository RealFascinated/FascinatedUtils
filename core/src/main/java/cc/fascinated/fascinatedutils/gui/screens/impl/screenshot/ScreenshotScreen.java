package cc.fascinated.fascinatedutils.gui.screens.impl.screenshot;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.common.util.NumberUtils;
import cc.fascinated.fascinatedutils.gui.components.CloseButton;
import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.PanelCard;
import cc.fascinated.fascinatedutils.gui.components.content.EmptyState;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.core.input.UiKeys;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.control.ClickOverlayNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.node.display.media.TextureNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.node.layout.GridNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.node.popup.ConfirmPopupNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.UiScreen;
import cc.fascinated.fascinatedutils.systems.screenshot.Screenshot;
import cc.fascinated.fascinatedutils.systems.screenshot.ScreenshotManager;
import java.util.List;

public class ScreenshotScreen extends UiScreen {
    private final Translator translator;

    private static final int LABEL_HEIGHT = 18;
    private static final int BUTTON_SIZE = 18;
    private static final int GAP = 8;
    private static final int MIN_CELL_WIDTH = 240;
    private static final int TEXTURE_MAX_HEIGHT = 300;
    private static final int CELL_BTN_HEIGHT = 18;
    private static final int CELL_FOOTER_HEIGHT = LABEL_HEIGHT + 4;
    private static final int DIVIDER_HEIGHT = 1;

    public ScreenshotScreen(ScreenContext context, Translator translator) {
        super(context);
        this.translator = translator;
    }

    @Override
    public String titleKey() {
        return "alumite.screenshot.screen.title";
    }

    @Override
    public boolean retainsPreviousScreen() {
        return false;
    }

    @Override
    protected UiNode composeContent() {
        List<Screenshot> screenshots = ScreenshotManager.getScreenshots();
        UiState<Integer> confirmDeleteIndex = stateStore.state("confirmDeleteIndex", -1);

        // Square full-screen sheet: a header row, a 1px divider and the thumbnail grid below.
        PositionedNode<?> header = new PositionedNode<>()
                .left(PanelCard.INSET).right(PanelCard.INSET).top(0).height(UiMetrics.BAR_HEIGHT)
                .rowGap(IconSlot.ROW_GAP);
        header.addChild(new TextNode(() -> translator.translate(screenshots.size() == 1 ? "alumite.screenshot.screen.title_one" : "alumite.screenshot.screen.title_fmt",
                        NumberUtils.formatWithCommas(screenshots.size())))
                .setBold(true)
                .setTextSize(TextSize.TITLE)
                .alignY(0.5f));
        header.addChild(new SpacerNode());
        header.addChild(new ButtonNode()
                .setLabel(translator.translate("alumite.screenshot.screen.open_folder"))
                .height(UiMetrics.CONTROL_HEIGHT)
                .setOnPress(context.openScreenshotFolder())
                .alignY(0.5f));
        header.addChild(new IconSlot(new CloseButton(translator, () -> screens.close(this))));

        ScrollColumnNode scrollColumn = new ScrollColumnNode()
                .setContentBottomPadding(PanelCard.INSET)
                .persistScroll("screenshot.list");
        if (!screenshots.isEmpty()) {
            GridNode grid = new GridNode()
                    .setMinCellWidth(MIN_CELL_WIDTH)
                    .setCellAspectRatio(16f / 9f)
                    .setRowFooterHeight(CELL_FOOTER_HEIGHT)
                    .setGap(GAP);
            for (int screenshotIndex = 0; screenshotIndex < screenshots.size(); screenshotIndex++) {
                final int viewerIndex = screenshotIndex;
                Screenshot screenshot = screenshots.get(screenshotIndex);

                // Buttons are hidden by default and shown on hover or keyboard focus, overlaid on the thumbnail.
                PositionedNode<?> buttonRow = new PositionedNode<>()
                        .fullWidth().height(CELL_BTN_HEIGHT).bottom(4).left(4)
                        .rowGap(4);
                buttonRow.setVisible(false);
                Runnable openViewer = () -> screens.open(new ScreenshotViewerScreen(context, translator, viewerIndex));

                buttonRow.addChild(new ButtonNode()
                        .size(BUTTON_SIZE, CELL_BTN_HEIGHT)
                        .setIconCenter(ModUiTextures.COPY.texture())
                        .setOnPress(() -> screenshot.copyToClipboard(translator, context.toasts()))
                        .setTooltip(() -> translator.translate("alumite.screenshot.viewer.copy"))
                        );

                buttonRow.addChild(new ButtonNode()
                        .size(BUTTON_SIZE, CELL_BTN_HEIGHT)
                        .setIconCenter(ModUiTextures.TRASH.texture())
                        .setVariant(ButtonNode.ButtonVariant.DANGER)
                        .setOnPress(() -> confirmDeleteIndex.set(viewerIndex))
                        .setTooltip(() -> translator.translate("alumite.screenshot.viewer.delete"))
                        );

                TextureNode texture = new TextureNode()
                        .setLoadedTextureSupplier(() -> screenshot.getTexture(TEXTURE_MAX_HEIGHT))
                        .setCornerRadius(4)
                        .setShowLoader(true)
                        .fullWidth().top(0).bottom(CELL_FOOTER_HEIGHT);
                texture.addChild(new ClickOverlayNode(openViewer) {
                    @Override
                    public boolean focusable() {
                        return true;
                    }

                    @Override
                    public boolean onKeyPress(UiEvent.KeyPress event) {
                        if (UiKeys.isActivationKey(event.key())) {
                            openViewer.run();
                            return true;
                        }
                        return false;
                    }
                }.full());
                texture.addChild(buttonRow);

                PositionedNode<?> cell = new RevealOnInteractionCellNode(buttonRow).full();
                cell.addChild(texture);

                cell.addChild(new TextNode(screenshot::getName)
                        .setColorResolver(UiTheme::textMuted)
                        .setTextSize(TextSize.SMALL)
                        .fullWidth().height(LABEL_HEIGHT).bottom(4)
                        .setTextAlign(0.5f, 1.0f));

                grid.addChild(cell);
            }
            PositionedNode<?> gridSlot = new PositionedNode<>()
                    .width((int) scale.screenWidth() - 2 * PanelCard.INSET)
                    .columnGap(0);
            gridSlot.addChild(grid);
            scrollColumn.addChild(gridSlot);
        }
        PositionedNode<?> body = new PositionedNode<>().fullWidth().top(UiMetrics.BAR_HEIGHT + DIVIDER_HEIGHT).bottom(0);
        if (screenshots.isEmpty()) {
            body.addChild(new EmptyState(null,
                    () -> translator.translate("alumite.screenshot.screen.empty"),
                    () -> translator.translate("alumite.screenshot.screen.empty_hint"), null));
        }
        else {
            // The area runs past the right inset so the list's scrollbar sits in the margin and the grid keeps its width.
            PositionedNode<?> gridArea = new PositionedNode<>()
                    .left(PanelCard.INSET).top(PanelCard.INSET)
                    .right(PanelCard.INSET - ScrollColumnNode.SCROLLBAR_RESERVE).bottom(0);
            gridArea.addChild(scrollColumn);
            body.addChild(gridArea);
        }

        PositionedNode<?> root = new PositionedNode<>().full();
        root.addChild(new RectNode().full().setFillResolver(UiTheme::panelFill));
        root.addChild(header);
        root.addChild(new RectNode().fullWidth().top(UiMetrics.BAR_HEIGHT).height(DIVIDER_HEIGHT).setFillResolver(UiTheme::divider));
        root.addChild(body);

        int deleteIdx = confirmDeleteIndex.get();
        if (deleteIdx >= 0 && deleteIdx < screenshots.size()) {
            Screenshot toDelete = screenshots.get(deleteIdx);
            root.addChild(new ConfirmPopupNode(translator)
                    .setTitle(translator.translate("alumite.screenshot.delete_popup.title"))
                    .setDescription(translator.translate("alumite.screenshot.delete_popup.message_fmt", toDelete.getName()))
                    .setConfirmLabel(translator.translate("alumite.screenshot.delete_popup.confirm"))
                    .setDestructive()
                    .setOnCancel(() -> confirmDeleteIndex.set(-1))
                    .setOnConfirm(() -> {
                        confirmDeleteIndex.set(-1);
                        ScreenshotManager.delete(toDelete);
                    }));
        }

        return root;
    }

    /**
     * Thumbnail cell that shows its action buttons while the pointer is over it or keyboard focus is inside it.
     */
    private static class RevealOnInteractionCellNode extends PositionedNode<RevealOnInteractionCellNode> {

        private final PositionedNode<?> revealedRow;

        RevealOnInteractionCellNode(PositionedNode<?> revealedRow) {
            this.revealedRow = revealedRow;
        }

        @Override
        public void layout(AlumiteGuiRenderer renderFrame, int parentX, int parentY, int parentWidth, int parentHeight) {
            revealedRow.setVisible(isInteracted(this));
            super.layout(renderFrame, parentX, parentY, parentWidth, parentHeight);
        }

        private static boolean isInteracted(UiNode node) {
            if (node.isHovered() || node.isFocused()) {
                return true;
            }
            for (UiNode child : node.childrenView()) {
                if (isInteracted(child)) {
                    return true;
                }
            }
            return false;
        }
    }
}
