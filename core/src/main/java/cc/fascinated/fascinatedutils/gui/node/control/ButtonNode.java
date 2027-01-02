package cc.fascinated.fascinatedutils.gui.node.control;

import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import cc.fascinated.fascinatedutils.common.math.Argb;
import cc.fascinated.fascinatedutils.gui.node.base.InteractiveNode;

import cc.fascinated.fascinatedutils.gui.anim.AnimHandle;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/**
 * A pressable control with an optional label and icons. The filled variants share the border of text inputs, so a button
 * beside an input looks the same height.
 */
public class ButtonNode extends InteractiveNode<ButtonNode> {

    /**
     * Visual style of a button.
     */
    public enum ButtonVariant {
        DEFAULT, PRIMARY, GHOST, PLAIN, SELECTED, DANGER
    }

    private static final int ICON_SIZE = 14;
    // Horizontal space between the edge and the label, or the edge and a leading icon.
    private static final int HORIZONTAL_PADDING = 11;
    private static final int ICON_GAP = 10;
    private static final int BORDER_THICKNESS = 1;

    private Supplier<String> labelSupplier;
    private Runnable onPress = () -> {};
    private final AnimHandle hoverAnim = new AnimHandle(0f);
    private Supplier<ButtonVariant> variantSupplier = () -> ButtonVariant.DEFAULT;
    private boolean leftAlignLabel;
    private boolean active;
    private boolean focusRingShown = true;
    private ToIntFunction<UiTheme> labelColorResolver;
    private ToIntFunction<UiTheme> fillResolver;
    private TextureRef leftIcon;
    private TextureRef rightIcon;
    private TextureRef centerIcon;
    private int horizontalPadding = HORIZONTAL_PADDING;
    private int cornerRadius = UiMetrics.RADIUS;
    private int iconSize = ICON_SIZE;
    private TextSize textSize = TextSize.BODY;

    public ButtonNode() {
        this.labelSupplier = () -> "";
    }

    public ButtonNode(Supplier<String> labelSupplier) {
        this.labelSupplier = labelSupplier == null ? () -> "" : labelSupplier;
    }

    public ButtonNode setLabel(String label) {
        this.labelSupplier = label == null ? () -> "" : () -> label;
        return this;
    }

    public ButtonNode setLabel(Supplier<String> labelSupplier) {
        this.labelSupplier = labelSupplier == null ? () -> "" : labelSupplier;
        return this;
    }

    public String label() {
        String label = labelSupplier.get();
        return label == null ? "" : label;
    }

    public ButtonNode setOnPress(Runnable onPress) {
        this.onPress = onPress == null ? () -> {} : onPress;
        return this;
    }

    public ButtonNode setLeftIcon(TextureRef leftIcon) {
        this.leftIcon = leftIcon;
        return this;
    }

    /**
     * Sets an icon at the right edge, such as a chevron. The label then starts at the left edge and is cut with an
     * ellipsis where it would run into the icon.
     *
     * @param rightIcon the icon to draw, or null for none
     * @return this button
     */
    public ButtonNode setRightIcon(TextureRef rightIcon) {
        this.rightIcon = rightIcon;
        return this;
    }

    /**
     * Sets the space between the left and right edges and the label or icons.
     *
     * @param horizontalPadding the padding in pixels
     * @return this button
     */
    public ButtonNode setHorizontalPadding(int horizontalPadding) {
        this.horizontalPadding = horizontalPadding;
        return this;
    }

    /**
     * Sets the corner radius of the fill and focus ring, so a button can fit inside a rounder frame.
     *
     * @param cornerRadius the radius in pixels
     * @return this button
     */
    public ButtonNode setCornerRadius(int cornerRadius) {
        this.cornerRadius = cornerRadius;
        return this;
    }

    /**
     * Sets a theme-dependent label colour.
     *
     * @param labelColorResolver resolves the label colour from the active theme; null restores the variant default
     * @return this button
     */
    public ButtonNode setLabelColorResolver(ToIntFunction<UiTheme> labelColorResolver) {
        this.labelColorResolver = labelColorResolver;
        return this;
    }

    /**
     * Replaces the variant's resting fill with a theme-dependent one, so a button can show a state the variant does not.
     *
     * @param fillResolver resolves the fill from the active theme; zero draws no fill, and null restores the variant fill
     * @return this button
     */
    public ButtonNode setFillResolver(ToIntFunction<UiTheme> fillResolver) {
        this.fillResolver = fillResolver;
        return this;
    }

    public ButtonNode setVariant(ButtonVariant variant) {
        this.variantSupplier = () -> variant == null ? ButtonVariant.DEFAULT : variant;
        return this;
    }

    public ButtonNode setVariant(Supplier<ButtonVariant> variantSupplier) {
        this.variantSupplier = variantSupplier == null ? () -> ButtonVariant.DEFAULT : variantSupplier;
        return this;
    }

    public ButtonNode setLeftAlignLabel(boolean leftAlignLabel) {
        this.leftAlignLabel = leftAlignLabel;
        return this;
    }

    /**
     * Keeps the button highlighted as if hovered, with a brighter border, while the menu it opened is showing.
     *
     * @param active whether the button's menu is open
     * @return this button
     */
    public ButtonNode setActive(boolean active) {
        this.active = active;
        return this;
    }

    /**
     * Turns the keyboard focus ring off for rows inside a menu, where the hover fill already marks the focused row and
     * the ring would be cut off by the menu's scrolling viewport.
     *
     * @return this button
     */
    public ButtonNode hideFocusRing() {
        this.focusRingShown = false;
        return this;
    }

    public ButtonNode setIconCenter(TextureRef centerIcon) {
        this.centerIcon = centerIcon;
        return this;
    }

    public ButtonNode setIconSize(int iconSize) {
        this.iconSize = Math.max(1, iconSize);
        return this;
    }

    /**
     * Sets the size of the label text, which also sets how the label is measured and centred.
     *
     * @param textSize the text size, {@link TextSize#BODY} by default
     * @return this button
     */
    public ButtonNode setTextSize(TextSize textSize) {
        this.textSize = textSize == null ? TextSize.BODY : textSize;
        return this;
    }

    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        return Math.max(minimumWidth(renderFrame), intrinsicHeight(renderFrame, parentWidth, 0));
    }

    @Override
    protected int intrinsicHeight(AlumiteGuiRenderer renderFrame, int parentHeight, int resolvedWidth) {
        return UiMetrics.CONTROL_HEIGHT;
    }

    /**
     * The narrowest width that still fits the label and icons.
     *
     * @param renderFrame the active renderer, used to measure the label
     * @return the minimum width in pixels
     */
    public int minimumWidth(AlumiteGuiRenderer renderFrame) {
        int iconCount = (leftIcon != null ? 1 : 0) + (rightIcon != null ? 1 : 0);
        return renderFrame.measureTextWidth(label(), false, textSize)
                + iconCount * (iconSize + ICON_GAP) + 2 * horizontalPadding;
    }

    @Override
    protected boolean activate() {
        onPress.run();
        return true;
    }

    @Override
    protected void inheritAnimationState(UiNode previous) {
        hoverAnim.snap(((ButtonNode) previous).hoverAnim.value());
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        int positionX = bounds().positionX();
        int positionY = bounds().positionY();
        int width = bounds().width();
        int height = bounds().height();
        boolean disabled = isDisabled();
        UiTheme theme = renderFrame.theme();
        ButtonVariant variant = variantSupplier.get();
        hoverAnim.target(!disabled && (active || isHovered() || isFocusVisible()) ? 1f : 0f);
        hoverAnim.tick(deltaSeconds);
        float hover = hoverAnim.value();
        boolean held = !disabled && isPressed() && isHovered();
        int defaultTextColor = switch (variant) {
            case PRIMARY -> theme.onAccent();
            case DANGER -> theme.onDanger();
            default -> theme.textPrimary();
        };
        int textColor = disabled ? theme.textDisabled() : labelColorResolver != null ? labelColorResolver.applyAsInt(theme) : defaultTextColor;

        boolean bordered = fillResolver == null && (variant == ButtonVariant.DEFAULT || variant == ButtonVariant.PRIMARY || variant == ButtonVariant.DANGER);
        if (fillResolver != null && !disabled) {
            int fill = fillResolver.applyAsInt(theme);
            if (fill != 0) {
                renderFrame.drawRoundedRect(positionX, positionY, width, height, cornerRadius, fill);
            }
            if (held) {
                renderFrame.drawRoundedRect(positionX, positionY, width, height, cornerRadius, theme.pressedFill());
            }
        } else if (disabled) {
            if (variant != ButtonVariant.GHOST && variant != ButtonVariant.PLAIN && variant != ButtonVariant.SELECTED) {
                renderFrame.drawRoundedRect(positionX, positionY, width, height, cornerRadius, theme.surfaceCard());
            }
        } else if (held) {
            int pressedFill = switch (variant) {
                case PRIMARY -> theme.accentPressed();
                case DANGER -> theme.dangerFillPressed();
                case SELECTED -> theme.selectedFillPressed();
                case DEFAULT, GHOST, PLAIN -> theme.pressedFill();
            };
            renderFrame.drawRoundedRect(positionX, positionY, width, height, cornerRadius, pressedFill);
        } else if (variant == ButtonVariant.GHOST) {
            if (hover > 0.01f) {
                renderFrame.drawRoundedRect(positionX, positionY, width, height, cornerRadius, Argb.srgbLerp(hover, theme.surfaceRaised() & 0x00FFFFFF, theme.surfaceRaised()));
            }
        } else if (variant == ButtonVariant.SELECTED) {
            renderFrame.drawRoundedRect(positionX, positionY, width, height, cornerRadius, theme.selectedFill());
        } else if (variant == ButtonVariant.PRIMARY) {
            renderFrame.drawRoundedRect(positionX, positionY, width, height, cornerRadius, Argb.srgbLerp(hover, theme.accent(), theme.accentHover()));
        } else if (variant == ButtonVariant.DANGER) {
            renderFrame.drawRoundedRect(positionX, positionY, width, height, cornerRadius, Argb.srgbLerp(hover, theme.dangerFill(), theme.dangerFillHover()));
        } else if (variant == ButtonVariant.DEFAULT) {
            renderFrame.drawRoundedRect(positionX, positionY, width, height, cornerRadius, Argb.srgbLerp(hover, theme.buttonFill(), theme.buttonFillHover()));
        }
        if (bordered) {
            renderFrame.drawRoundedRectFrame(positionX, positionY, width, height, cornerRadius, active ? theme.buttonBorderHover() : theme.controlBorder(), 0, BORDER_THICKNESS);
        }
        if (focusRingShown) {
            drawFocusRing(renderFrame, positionX, positionY, width, height, cornerRadius);
        }

        String label = label();
        int iconY = positionY + (height - iconSize) / 2;
        if (centerIcon != null) {
            renderFrame.drawTexture(centerIcon, positionX + (width - iconSize) / 2, iconY, iconSize, iconSize, textColor);
        }
        if (leftIcon != null) {
            renderFrame.drawTexture(leftIcon, positionX + horizontalPadding, iconY, iconSize, iconSize, textColor);
        }
        if (rightIcon != null) {
            renderFrame.drawTexture(rightIcon, positionX + width - horizontalPadding - iconSize, iconY, iconSize, iconSize, textColor);
        }
        if (label.isEmpty()) {
            return;
        }
        int textWidth = renderFrame.measureTextWidth(label, false, textSize);
        if (rightIcon != null) {
            int availableWidth = width - 2 * horizontalPadding - iconSize - UiMetrics.SPACE_XS - (leftIcon != null ? iconSize + ICON_GAP : 0);
            if (textWidth > availableWidth) {
                label = renderFrame.wrapLines(label, availableWidth / textSize.getScale(), false, 1).getFirst();
            }
        }
        int leftTextInset = leftIcon != null ? horizontalPadding + iconSize + ICON_GAP : 0;
        int textAreaWidth = Math.max(0, width - leftTextInset);
        int textX;
        if (leftIcon != null) {
            textX = positionX + leftTextInset;
        } else if (leftAlignLabel || rightIcon != null) {
            textX = positionX + horizontalPadding;
        } else {
            textX = positionX + (textAreaWidth - textWidth) / 2;
        }
        renderFrame.drawText(label, textX, positionY + (height - renderFrame.fontHeight(textSize)) / 2, textColor, false, false, textSize);
    }
}
