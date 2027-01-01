package cc.fascinated.fascinatedutils.gui.components.content;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * A colour value: its swatch followed by a button showing the hex code, which opens the picker.
 */
public class ColorField extends PositionedNode<ColorField> {
    // Fits the widest hex code, so the buttons of stacked fields line up.
    private static final int HEX_WIDTH = 92;

    /**
     * Width of the whole field, for layouts that reserve a column for it.
     */
    public static final int WIDTH = UiMetrics.SWATCH_SIZE + UiMetrics.SPACE_SM + HEX_WIDTH;

    /**
     * Creates the field, {@link #WIDTH} wide.
     *
     * @param swatchArgb supplies the colour the swatch shows
     * @param hex supplies the button label
     * @param onPress runs when the button is pressed
     * @param controlHeight the button height, matching the controls beside the field
     */
    public ColorField(IntSupplier swatchArgb, Supplier<String> hex, Runnable onPress, int controlHeight) {
        height(controlHeight).rowGap(UiMetrics.SPACE_SM);
        addChild(new RectNode()
                .size(UiMetrics.SWATCH_SIZE, UiMetrics.SWATCH_SIZE)
                .setCornerRadius(UiMetrics.SWATCH_RADIUS)
                .setFillSupplier(swatchArgb)
                .setBorderResolver(UiTheme::controlBorder)
                .alignY(0.5f));
        addChild(new ButtonNode(hex)
                .setOnPress(onPress)
                .size(HEX_WIDTH, controlHeight));
    }
}
