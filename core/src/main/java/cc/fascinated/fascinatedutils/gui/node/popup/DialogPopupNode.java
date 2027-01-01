package cc.fascinated.fascinatedutils.gui.node.popup;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A popup with a left-aligned title, a column of content and a cancel and confirm button row at the bottom right.
 * Dismissing the popup, by clicking outside or pressing Escape, counts as cancelling. The popup has a fixed width
 * and is as tall as its content.
 *
 * @param <T> the concrete popup type, returned from fluent setters
 */
public abstract class DialogPopupNode<T extends DialogPopupNode<T>> extends PopupNode<T> {
    private static final int WIDTH = 280;

    private Supplier<String> titleSupplier = () -> "";
    private final Translator translator;
    private Supplier<String> confirmLabelSupplier;
    private Runnable onCancel = () -> {};
    private Runnable onConfirm = () -> {};
    private int footerGap = PADDING;

    private final PositionedNode<?> body = new PositionedNode<>().left(PADDING).right(PADDING).top(PADDING).columnGap(TITLE_GAP);
    private final ButtonNode confirmButton;

    protected DialogPopupNode(Translator translator) {
        this.translator = translator;
        this.confirmLabelSupplier = () -> translator.translate("alumite.common.confirm");
        setOnDismiss(() -> onCancel.run());

        body.addChild(createTitle(() -> titleSupplier.get()));
        addChild(body);

        ButtonNode cancelButton = new ButtonNode(() -> translator.translate("alumite.common.cancel"))
                .setOnPress(() -> onCancel.run());
        cancelButton.size(UiMetrics.DIALOG_BUTTON_WIDTH, UiMetrics.CONTROL_HEIGHT);
        confirmButton = new ButtonNode(() -> confirmLabelSupplier.get())
                .setVariant(ButtonNode.ButtonVariant.PRIMARY)
                .setOnPress(this::confirm);
        confirmButton.size(UiMetrics.DIALOG_BUTTON_WIDTH, UiMetrics.CONTROL_HEIGHT);

        PositionedNode<?> buttonRow = new PositionedNode<>().height(UiMetrics.CONTROL_HEIGHT).rowGap(BUTTON_GAP).right(PADDING).bottom(PADDING);
        buttonRow.addChild(cancelButton);
        buttonRow.addChild(confirmButton);
        addChild(buttonRow);
    }

    /**
     * Sets the heading.
     *
     * @param titleSupplier supplies the heading text each frame
     * @return this popup
     */
    public T setTitle(Supplier<String> titleSupplier) {
        this.titleSupplier = titleSupplier == null ? () -> "" : titleSupplier;
        return self();
    }

    /**
     * Sets a fixed heading.
     *
     * @param title the heading text
     * @return this popup
     */
    public T setTitle(String title) {
        String text = title == null ? "" : title;
        return setTitle(() -> text);
    }

    /**
     * Sets the confirm button label.
     *
     * @param confirmLabelSupplier supplies the label each frame; null restores the default "Confirm"
     * @return this popup
     */
    public T setConfirmLabel(Supplier<String> confirmLabelSupplier) {
        this.confirmLabelSupplier = confirmLabelSupplier == null ? () -> translator.translate("alumite.common.confirm") : confirmLabelSupplier;
        return self();
    }

    /**
     * Sets a fixed confirm button label.
     *
     * @param confirmLabel the label; null restores the default "Confirm"
     * @return this popup
     */
    public T setConfirmLabel(String confirmLabel) {
        return setConfirmLabel(confirmLabel == null ? null : () -> confirmLabel);
    }

    /**
     * Marks the action as destructive by filling the confirm button with the danger tone.
     *
     * @return this popup
     */
    public T setDestructive() {
        confirmButton.setVariant(ButtonNode.ButtonVariant.DANGER);
        return self();
    }

    /**
     * Sets when the confirm button is disabled.
     *
     * @param confirmDisabled supplies whether confirming is currently not allowed; null means always allowed
     * @return this popup
     */
    public T setConfirmDisabled(BooleanSupplier confirmDisabled) {
        confirmButton.setDisabled(confirmDisabled);
        return self();
    }

    /**
     * Sets what happens when the user cancels, clicks the cancel button or dismisses the popup.
     *
     * @param onCancel the action; null does nothing
     * @return this popup
     */
    public T setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel == null ? () -> {} : onCancel;
        return self();
    }

    /**
     * Sets what happens when the user presses the confirm button.
     *
     * @param onConfirm the action; null does nothing
     * @return this popup
     */
    public T setOnConfirm(Runnable onConfirm) {
        this.onConfirm = onConfirm == null ? () -> {} : onConfirm;
        return self();
    }

    /**
     * Runs the confirm action the same way the confirm button does, and does nothing while confirming is disabled.
     * Subclasses call this for other triggers such as pressing Enter in an input.
     */
    protected void confirm() {
        if (!confirmButton.isDisabled()) {
            onConfirm.run();
        }
    }

    /**
     * Adds content below the title.
     *
     * @param contentNode the node to stack below the existing content
     */
    protected void addContent(UiNode contentNode) {
        body.addChild(contentNode);
    }

    /**
     * Sets the space between the content and the buttons, for content whose last row is already a spacer.
     *
     * @param footerGap the gap in pixels
     */
    protected void setFooterGap(int footerGap) {
        this.footerGap = footerGap;
    }

    @Override
    protected void configurePopup(AlumiteGuiRenderer renderFrame, int availableWidth, int availableHeight) {
        int width = availableWidth > 0 ? Math.min(WIDTH, availableWidth) : WIDTH;
        int bodyHeight = body.measure(renderFrame, width, availableHeight).height();
        setPopupWidth(width);
        setPopupHeight(PADDING + bodyHeight + footerGap + UiMetrics.CONTROL_HEIGHT + PADDING);
    }
}
