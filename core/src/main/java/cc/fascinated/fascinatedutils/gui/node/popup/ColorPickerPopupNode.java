package cc.fascinated.fascinatedutils.gui.node.popup;

import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.platform.input.text.TextInput;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.math.Argb;
import cc.fascinated.fascinatedutils.gui.node.control.SwitchNode;

import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;

import cc.fascinated.fascinatedutils.gui.node.display.RectNode;

import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;

import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextInputNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextParser;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * A popup for editing a {@link SettingColor} with a saturation and value area, a hue bar, a hex field and a rainbow
 * switch. The editing state lives in this node and is carried to the freshly composed popup by {@link #inheritState},
 * so a screen can compose a new popup on every recompose.
 */
public class ColorPickerPopupNode extends PopupNode<ColorPickerPopupNode> {

    /**
     * Bottom edge of the saturation and value area. It is black by definition of the HSV model, whatever the theme.
     */
    private static final int OPAQUE_BLACK = 0xFF000000;
    private static final int CLEAR_BLACK = 0x00000000;
    private static final int OPAQUE_ALPHA = 0xFF000000;
    private static final int THUMB_SHADOW = 0x73000000;
    private static final int POPUP_WIDTH = 240;
    private static final int GAP = 12;
    private static final int BODY_WIDTH = POPUP_WIDTH - PADDING * 2;
    private static final int SV_HEIGHT = 130;
    private static final int SV_RADIUS = 6;
    private static final int HUE_HEIGHT = 10;
    private static final int THUMB_RADIUS = 7;
    private static final int THUMB_RING = 2;
    private static final int HEX_MAX_LENGTH = 7;
    private static final float DEGREES = 360f;

    private final SettingColor editingColor;
    private final Consumer<SettingColor> onApply;
    private float hue;
    private float saturation;
    private float value;

    private final TextNode titleNode;
    private final SvAreaNode svArea;
    private final HueBarNode hueBar;
    private final PositionedNode<?> hexWrapper;
    private final TextInputNode<String> hexInput;
    private final RectNode previewRect;
    private final TextNode rainbowLabel;
    private final SwitchNode rainbowSwitch;
    private final ButtonNode applyButton;
    private final ButtonNode cancelButton;

    /**
     * Creates the popup.
     *
     * @param currentColor the colour to start editing, copied
     * @param onApply      receives a copy of the edited colour when the user applies it
     * @param onCancel     runs when the user cancels or dismisses the popup
     */
    public ColorPickerPopupNode(Translator translator, TextInput textInput, SettingColor currentColor, Consumer<SettingColor> onApply, Runnable onCancel) {
        setPopupWidth(POPUP_WIDTH);
        setOnDismiss(onCancel);
        this.editingColor = currentColor.copy();
        this.onApply = onApply;

        titleNode = createTitle(() -> translator.translate("alumite.color_picker.title"));
        svArea = new SvAreaNode();
        hueBar = new HueBarNode();
        hexInput = new TextInputNode<>(TextParser.STRING, textInput)
                .setMaxLength(HEX_MAX_LENGTH)
                .setPlaceholder("#RRGGBB")
                .setOnChange(this::onHexChanged)
                .setOnSubmit(this::onHexSubmitted);
        hexWrapper = new PositionedNode<>();
        hexWrapper.addChild(hexInput);
        previewRect = new RectNode()
                .setCornerRadius(UiMetrics.RADIUS)
                .setFillSupplier(editingColor::getResolvedArgb)
                .setBorderResolver(UiTheme::controlBorder);
        rainbowLabel = new TextNode(() -> translator.translate("alumite.color_picker.rainbow")).setTextAlign(0f, 0.5f);
        rainbowSwitch = new SwitchNode().setOnChange(editingColor::setRainbow);
        applyButton = new ButtonNode(() -> translator.translate("alumite.color_picker.apply"))
                .setVariant(ButtonNode.ButtonVariant.PRIMARY)
                .setOnPress(this::applyAndClose);
        cancelButton = new ButtonNode(() -> translator.translate("alumite.common.cancel")).setOnPress(onCancel);

        for (UiNode childNode : new UiNode[]{titleNode, svArea, hueBar, previewRect, hexWrapper, rainbowLabel, rainbowSwitch, cancelButton, applyButton}) {
            addChild(childNode);
        }
        svArea.full();
        hueBar.full();
        hexWrapper.full();
        previewRect.full();
        rainbowLabel.full();
        rainbowSwitch.full();
        cancelButton.full();
        applyButton.full();

        adoptEditingColor();
    }

    @Override
    protected void inheritState(UiNode previous) {
        super.inheritState(previous);
        ColorPickerPopupNode previousPopup = (ColorPickerPopupNode) previous;
        editingColor.set(previousPopup.editingColor);
        hue = previousPopup.hue;
        saturation = previousPopup.saturation;
        value = previousPopup.value;
        rainbowSwitch.setChecked(editingColor.isRainbow());
        // Text the user is typing in the hex field survives; it is only rewritten when something else changed the colour.
        if (!previousPopup.hexInput.isFocused()) {
            refreshHexInput();
        }
    }

    @Override
    protected void configurePopup(AlumiteGuiRenderer renderFrame, int availableWidth, int availableHeight) {
        setPopupHeight(PADDING + renderFrame.fontHeight(TextSize.TITLE) + TITLE_GAP + SV_HEIGHT + GAP + HUE_HEIGHT + GAP
                + UiMetrics.CONTROL_HEIGHT + GAP + SwitchNode.TRACK_HEIGHT + GAP + UiMetrics.CONTROL_HEIGHT + PADDING);
    }

    @Override
    protected void arrangePopupChildren(AlumiteGuiRenderer renderFrame, int panelX, int panelY, int panelWidth, int panelHeight) {
        int titleHeight = renderFrame.fontHeight(TextSize.TITLE);
        int bodyX = panelX + PADDING;
        int cursorY = panelY + PADDING;

        titleNode.layout(renderFrame, bodyX, cursorY, BODY_WIDTH, titleHeight);
        cursorY += titleHeight + TITLE_GAP;
        svArea.layout(renderFrame, bodyX, cursorY, BODY_WIDTH, SV_HEIGHT);
        cursorY += SV_HEIGHT + GAP;
        hueBar.layout(renderFrame, bodyX, cursorY, BODY_WIDTH, HUE_HEIGHT);
        cursorY += HUE_HEIGHT + GAP;
        previewRect.layout(renderFrame, bodyX, cursorY, UiMetrics.CONTROL_HEIGHT, UiMetrics.CONTROL_HEIGHT);
        int hexOffset = UiMetrics.CONTROL_HEIGHT + UiMetrics.SPACE_SM;
        hexWrapper.layout(renderFrame, bodyX + hexOffset, cursorY, BODY_WIDTH - hexOffset, UiMetrics.CONTROL_HEIGHT);
        cursorY += UiMetrics.CONTROL_HEIGHT + GAP;
        rainbowLabel.layout(renderFrame, bodyX, cursorY, BODY_WIDTH - SwitchNode.TRACK_WIDTH, SwitchNode.TRACK_HEIGHT);
        rainbowSwitch.layout(renderFrame, bodyX + BODY_WIDTH - SwitchNode.TRACK_WIDTH, cursorY, SwitchNode.TRACK_WIDTH, SwitchNode.TRACK_HEIGHT);
        cursorY += SwitchNode.TRACK_HEIGHT + GAP;
        int buttonWidth = (BODY_WIDTH - BUTTON_GAP) / 2;
        cancelButton.layout(renderFrame, bodyX, cursorY, buttonWidth, UiMetrics.CONTROL_HEIGHT);
        applyButton.layout(renderFrame, bodyX + buttonWidth + BUTTON_GAP, cursorY, buttonWidth, UiMetrics.CONTROL_HEIGHT);
    }

    /**
     * Derives hue, saturation, value, the rainbow switch and the hex field from the edited colour.
     */
    private void adoptEditingColor() {
        float[] hsv = editingColor.toHsv();
        hue = hsv[0];
        saturation = hsv[1];
        value = hsv[2];
        rainbowSwitch.setChecked(editingColor.isRainbow());
        refreshHexInput();
    }

    /**
     * Writes the picker's hue, saturation and value back into the edited colour and the hex field.
     */
    private void syncColor() {
        int rgb = Argb.hsvToRgb(hue / DEGREES, saturation, value);
        editingColor.setRed(Argb.red(rgb));
        editingColor.setGreen(Argb.green(rgb));
        editingColor.setBlue(Argb.blue(rgb));
        // Rewriting the field would reset the caret and undo history of text being typed in it.
        if (!hexInput.isFocused()) {
            refreshHexInput();
        }
    }

    private void refreshHexInput() {
        hexInput.setValue(String.format(Locale.ROOT, "#%02X%02X%02X", editingColor.getRed(), editingColor.getGreen(), editingColor.getBlue()));
    }

    private void onHexChanged(String text) {
        String digits = hexDigits(text);
        if (digits.length() == 6) {
            applyHex(Integer.parseInt(digits, 16));
        }
    }

    private void onHexSubmitted(String text) {
        String digits = hexDigits(text);
        if (digits.length() == 3) {
            int red = Character.digit(digits.charAt(0), 16);
            int green = Character.digit(digits.charAt(1), 16);
            int blue = Character.digit(digits.charAt(2), 16);
            applyHex((red * 0x11) << 16 | (green * 0x11) << 8 | blue * 0x11);
            refreshHexInput();
        } else if (digits.length() == 6) {
            applyHex(Integer.parseInt(digits, 16));
            refreshHexInput();
        }
    }

    private static String hexDigits(String text) {
        return text.toUpperCase(Locale.ROOT).replaceAll("[^0-9A-F]", "");
    }

    private void applyHex(int rgb) {
        editingColor.setRed(Argb.red(rgb));
        editingColor.setGreen(Argb.green(rgb));
        editingColor.setBlue(Argb.blue(rgb));
        editingColor.setRainbow(false);
        float[] hsv = editingColor.toHsv();
        hue = hsv[0];
        saturation = hsv[1];
        value = hsv[2];
        rainbowSwitch.setChecked(false);
    }

    private void applyAndClose() {
        // Hand over a copy: the stored colour must not alias the one this popup keeps editing.
        onApply.accept(editingColor.copy());
    }

    private static void drawThumb(AlumiteGuiRenderer renderFrame, float centerX, float centerY, int fillArgb) {
        drawDisc(renderFrame, centerX, centerY, THUMB_RADIUS + 1, THUMB_SHADOW);
        drawDisc(renderFrame, centerX, centerY, THUMB_RADIUS, renderFrame.theme().crosshairInner());
        drawDisc(renderFrame, centerX, centerY, THUMB_RADIUS - THUMB_RING, fillArgb);
    }

    private static void drawDisc(AlumiteGuiRenderer renderFrame, float centerX, float centerY, int radius, int argb) {
        renderFrame.drawRoundedRect(centerX - radius, centerY - radius, radius * 2, radius * 2, radius, argb);
    }

    /**
     * A node that takes the pointer as a drag surface: a left press starts the drag and the pointer keeps updating the
     * color while it is held.
     *
     * @param <T> the concrete node type
     */
    private abstract class DraggableAreaNode<T extends DraggableAreaNode<T>> extends PositionedNode<T> {

        @Override
        public boolean hitTarget() {
            return true;
        }

        @Override
        public boolean onPointerPress(UiEvent.PointerPress event) {
            if (event.button() != PointerButton.LEFT) {
                return false;
            }
            updateFromPointer(event.pointerX(), event.pointerY());
            return true;
        }

        @Override
        public boolean onPointerMove(float pointerX, float pointerY) {
            if (!isPressed()) {
                return false;
            }
            updateFromPointer(pointerX, pointerY);
            return true;
        }

        /**
         * Applies the pointer position to the color this node edits.
         *
         * @param pointerX the pointer x position in screen units
         * @param pointerY the pointer y position in screen units
         */
        protected abstract void updateFromPointer(float pointerX, float pointerY);
    }

    private class SvAreaNode extends DraggableAreaNode<SvAreaNode> {

        @Override
        protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
            int positionX = bounds().positionX();
            int positionY = bounds().positionY();
            int width = bounds().width();
            int height = bounds().height();

            float hueFraction = hue / DEGREES;
            int pureHue = OPAQUE_ALPHA | Argb.hsvToRgb(hueFraction, 1f, 1f);
            // The rounded end caps only supply the smooth corner rim; the columns inside it carry the saturation ramp.
            renderFrame.drawRoundedRect(positionX, positionY, SV_RADIUS * 2, height, SV_RADIUS, OPAQUE_ALPHA | Argb.hsvToRgb(hueFraction, 0f, 1f));
            renderFrame.drawRoundedRect(positionX + width - SV_RADIUS * 2, positionY, SV_RADIUS * 2, height, SV_RADIUS, pureHue);
            for (int column = 0; column < width; column++) {
                float columnSaturation = column / (float) (width - 1);
                float inset = cornerInset(Math.min(column, width - 1 - column));
                renderFrame.drawRect(positionX + column, positionY + inset, 1, height - inset * 2, OPAQUE_ALPHA | Argb.hsvToRgb(hueFraction, columnSaturation, 1f));
            }
            renderFrame.drawRoundedVerticalGradient(positionX, positionY, width, height, SV_RADIUS, CLEAR_BLACK, OPAQUE_BLACK);

            drawThumb(renderFrame, positionX + saturation * width, positionY + (1f - value) * height,
                    OPAQUE_ALPHA | Argb.hsvToRgb(hueFraction, saturation, value));
        }

        /**
         * How far a column must stay from the top and bottom edges to fit inside the rounded corner.
         */
        private float cornerInset(int distanceFromSide) {
            if (distanceFromSide >= SV_RADIUS) {
                return 0f;
            }
            float fromCenter = SV_RADIUS - distanceFromSide;
            return SV_RADIUS - (float) Math.sqrt(SV_RADIUS * SV_RADIUS - fromCenter * fromCenter);
        }

        @Override
        protected void updateFromPointer(float pointerX, float pointerY) {
            saturation = Math.clamp((pointerX - bounds().positionX()) / Math.max(1, bounds().width()), 0f, 1f);
            value = 1f - Math.clamp((pointerY - bounds().positionY()) / Math.max(1, bounds().height()), 0f, 1f);
            syncColor();
        }
    }

    private class HueBarNode extends DraggableAreaNode<HueBarNode> {

        @Override
        protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
            int positionX = bounds().positionX();
            int positionY = bounds().positionY();
            int width = bounds().width();
            int height = bounds().height();
            float radius = height / 2f;
            int red = OPAQUE_ALPHA | Argb.hsvToRgb(0f, 1f, 1f);

            renderFrame.drawRoundedRect(positionX, positionY, height, height, radius, red);
            renderFrame.drawRoundedRect(positionX + width - height, positionY, height, height, radius, red);
            // The ramp spans only the thumb's travel, so the thumb's centre always sits on the colour it selects.
            int travel = Math.max(1, width - THUMB_RADIUS * 2);
            for (int column = height / 2; column < width - height / 2; column++) {
                float columnHue = Math.clamp((column + 0.5f - THUMB_RADIUS) / travel, 0f, 1f);
                renderFrame.drawRect(positionX + column, positionY, 1, height, OPAQUE_ALPHA | Argb.hsvToRgb(columnHue, 1f, 1f));
            }

            drawThumb(renderFrame, positionX + THUMB_RADIUS + hue / DEGREES * travel, positionY + radius,
                    OPAQUE_ALPHA | Argb.hsvToRgb(hue / DEGREES, 1f, 1f));
        }

        @Override
        protected void updateFromPointer(float pointerX, float pointerY) {
            int travel = Math.max(1, bounds().width() - THUMB_RADIUS * 2);
            hue = Math.clamp((pointerX - bounds().positionX() - THUMB_RADIUS) / travel, 0f, 1f) * DEGREES;
            syncColor();
        }
    }
}
