package cc.fascinated.fascinatedutils.gui.node.popup;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextInputNode;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Asks the user for a single line of text, with an optional validation message under the input.
 */
@Accessors(fluent = true)
public class TextPromptPopupNode extends DialogPopupNode<TextPromptPopupNode> {

    // Replaces the footer gap, so showing a message never moves the buttons.
    private static final int ERROR_SLOT_HEIGHT = 24;
    // Keeps the message near its input and leaves more room above the buttons.
    private static final float ERROR_ALIGN_Y = 0.3f;

    @Getter
    private final TextInputNode<String> input;
    private Supplier<String> errorSupplier = () -> null;

    /**
     * Creates a popup asking for a single line of text.
     *
     * @param title           supplies the heading text
     * @param input           shared input node whose value the confirm callback should read
     * @param confirmLabel    supplies the confirm button label
     * @param confirmDisabled supplies whether the confirm button is currently disabled
     */
    public TextPromptPopupNode(Translator translator, Supplier<String> title, TextInputNode<String> input, Supplier<String> confirmLabel, BooleanSupplier confirmDisabled) {
        super(translator);
        this.input = input;
        setTitle(title);
        setConfirmLabel(confirmLabel);
        setConfirmDisabled(confirmDisabled);

        input.setOnSubmit(ignored -> confirm());
        PositionedNode<?> inputHost = new PositionedNode<>().fullWidth().height(UiMetrics.CONTROL_HEIGHT);
        inputHost.addChild(input);
        TextNode errorNode = new TextNode(() -> errorSupplier.get());
        errorNode.setColorResolver(UiTheme::danger).setTextSize(TextSize.SMALL).setTextAlign(0f, ERROR_ALIGN_Y).fullWidth().height(ERROR_SLOT_HEIGHT);

        PositionedNode<?> field = new PositionedNode<>().fullWidth().columnGap(0);
        field.addChild(inputHost);
        field.addChild(errorNode);
        addContent(field);
        setFooterGap(0);
    }

    /**
     * Sets the validation message shown under the input.
     *
     * @param errorSupplier supplies the message, or null or blank when the input is valid
     * @return this popup
     */
    public TextPromptPopupNode setErrorSupplier(Supplier<String> errorSupplier) {
        this.errorSupplier = errorSupplier == null ? () -> null : errorSupplier;
        return this;
    }
}
