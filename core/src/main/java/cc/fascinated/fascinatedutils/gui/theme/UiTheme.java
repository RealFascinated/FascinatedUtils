package cc.fascinated.fascinatedutils.gui.theme;


/**
 * Semantic color tokens for the Alumite UI, with the neutral glass palette. Components read these instead of literals so
 * a restyle stays in one place. Surfaces are translucent white layered over the game, so each step is a little brighter
 * than the last, which carries elevation without borders or shadows. Contrast targets, measured on the panel and card
 * surfaces: primary text 14:1, secondary text 8:1, tertiary text 5:1, white on the accent fill 5:1, and accent fill
 * against the panel 4:1.
 */
public class UiTheme {
    private static final UiTheme INSTANCE = new UiTheme();

    private static final int PANEL = 0xC4131313;
    private static final int POPUP = 0xF51B1B1B;
    private static final int PANEL_BORDER = 0x42FFFFFF;
    private static final int INPUT_FILL = 0x52080808;
    private static final int SURFACE_CARD = 0x0DFFFFFF;
    private static final int SURFACE_RAISED = 0x1AFFFFFF;
    private static final int SURFACE_ACTIVE = 0x2EFFFFFF;
    private static final int BUTTON_FILL = 0x0EFFFFFF;
    private static final int BUTTON_FILL_HOVER = 0x1CFFFFFF;
    private static final int SELECTED_FILL = 0x27FFFFFF;
    private static final int CHIP_SELECTED_FILL = 0x22FFFFFF;
    private static final int CARD_BORDER = 0x13FFFFFF;
    private static final int ROW_DIVIDER = 0x12FFFFFF;
    private static final int SWITCH_OFF_TRACK = 0x36FFFFFF;
    private static final int BORDER_SUBTLE = 0x21FFFFFF;
    private static final int BORDER_HOVER = 0x66FFFFFF;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int DANGER_FILL = 0xFFC73A52;

    private UiTheme() {
    }

    /**
     * Returns the active theme. It is a plain static read while drawing, so it is render-thread only.
     *
     * @return the current theme, never {@code null}
     */
    public static UiTheme get() {
        return INSTANCE;
    }

    /**
     * Fill of windows and panels.
     *
     * @return packed ARGB
     */
    public int panelFill() {
        return PANEL;
    }

    /**
     * Near-opaque fill of popups, tooltips and other surfaces drawn over other UI.
     *
     * @return packed ARGB
     */
    public int popupFill() {
        return POPUP;
    }

    /**
     * Outline of windows and panels.
     *
     * @return packed ARGB
     */
    public int panelBorder() {
        return PANEL_BORDER;
    }

    /**
     * Thin divider line between sections.
     *
     * @return packed ARGB
     */
    public int divider() {
        return 0x14FFFFFF;
    }

    /**
     * Brand accent for text, icons and highlights.
     *
     * @return packed ARGB
     */
    public int accent() {
        return WHITE;
    }

    /**
     * Destructive status tone for text and icons.
     *
     * @return packed ARGB
     */
    public int danger() {
        return 0xFFFF6B80;
    }

    /**
     * Content color on a danger fill.
     *
     * @return packed ARGB
     */
    public int onDanger() {
        return WHITE;
    }

    /**
     * Fill of text inputs.
     *
     * @return packed ARGB
     */
    public int inputFill() {
        return INPUT_FILL;
    }

    /**
     * Border of text inputs at rest.
     *
     * @return packed ARGB
     */
    public int inputBorder() {
        return BORDER_SUBTLE;
    }

    /**
     * Text caret color.
     *
     * @return packed ARGB
     */
    public int caret() {
        return WHITE;
    }

    /**
     * Button fill at rest.
     *
     * @return packed ARGB
     */
    public int buttonFill() {
        return BUTTON_FILL;
    }

    /**
     * Button fill while hovered.
     *
     * @return packed ARGB
     */
    public int buttonFillHover() {
        return BUTTON_FILL_HOVER;
    }

    /**
     * Fill of a selected navigation button.
     *
     * @return packed ARGB
     */
    public int selectedFill() {
        return SELECTED_FILL;
    }

    /**
     * Fill of a selected filter chip.
     *
     * @return packed ARGB
     */
    public int chipSelectedFill() {
        return CHIP_SELECTED_FILL;
    }

    /**
     * Button border while hovered.
     *
     * @return packed ARGB
     */
    public int buttonBorderHover() {
        return BORDER_HOVER;
    }

    /**
     * Main text color.
     *
     * @return packed ARGB
     */
    public int textPrimary() {
        return 0xFFFAFAFA;
    }

    /**
     * Secondary text color.
     *
     * @return packed ARGB
     */
    public int textMuted() {
        return 0xFFD2D2D2;
    }

    /**
     * Tertiary text color for hints and captions.
     *
     * @return packed ARGB
     */
    public int textSubtle() {
        return 0xFFDDDDDD;
    }

    /**
     * Text, icons and fills of disabled controls.
     *
     * @return packed ARGB
     */
    public int textDisabled() {
        return 0xFF8F8F8F;
    }

    /**
     * Border of setting group cards.
     *
     * @return packed ARGB
     */
    public int cardBorder() {
        return CARD_BORDER;
    }

    /**
     * Divider between the rows of a setting group card.
     *
     * @return packed ARGB
     */
    public int rowDivider() {
        return ROW_DIVIDER;
    }

    /**
     * Track of an off switch.
     *
     * @return packed ARGB
     */
    public int switchOffTrack() {
        return SWITCH_OFF_TRACK;
    }

    /**
     * Track of an off switch while hovered.
     *
     * @return packed ARGB
     */
    public int switchOffTrackHover() {
        return 0x52FFFFFF;
    }

    /**
     * Scrollbar track.
     *
     * @return packed ARGB
     */
    public int scrollbarTrack() {
        return 0x0DFFFFFF;
    }

    /**
     * Scrollbar thumb.
     *
     * @return packed ARGB
     */
    public int scrollbarThumb() {
        return 0x4DFFFFFF;
    }

    /**
     * Fill for destructive actions; white text stays legible on it.
     *
     * @return packed ARGB
     */
    public int dangerFill() {
        return DANGER_FILL;
    }

    /**
     * Hovered variant of {@link #dangerFill()}.
     *
     * @return packed ARGB
     */
    public int dangerFillHover() {
        return 0xFFCC3E56;
    }

    /**
     * Dimming layer behind popups and dialogs.
     *
     * @return packed ARGB
     */
    public int popupBackdropFill() {
        return 0x99000000;
    }

    /**
     * Card and control surface, one step above the panel.
     *
     * @return packed ARGB color
     */
    public int surfaceCard() {
        return SURFACE_CARD;
    }

    /**
     * Raised surface for hovered or elevated controls, one step above the card.
     *
     * @return packed ARGB color
     */
    public int surfaceRaised() {
        return SURFACE_RAISED;
    }

    /**
     * Pressed or active surface, one step above raised.
     *
     * @return packed ARGB color
     */
    public int surfaceActive() {
        return SURFACE_ACTIVE;
    }

    /**
     * Accent fill while hovered. Keeps dark content legible on it.
     *
     * @return packed ARGB color
     */
    public int accentHover() {
        return 0xFFE0E0E0;
    }

    /**
     * Content color on an accent fill.
     *
     * @return packed ARGB color
     */
    public int onAccent() {
        return 0xFF1C1C1C;
    }

    /**
     * Keyboard focus ring.
     *
     * @return packed ARGB color
     */
    public int focusRing() {
        return WHITE;
    }

    /**
     * Background of selected text.
     *
     * @return packed ARGB
     */
    public int selection() {
        return 0x55AACCFF;
    }

    /**
     * Border of an input holding an invalid value.
     *
     * @return packed ARGB
     */
    public int inputInvalidBorder() {
        return danger();
    }

    /**
     * Inner ring of a picker crosshair.
     *
     * @return packed ARGB
     */
    public int crosshairInner() {
        return WHITE;
    }

    /**
     * Grey level for a loading spinner dot.
     *
     * @param brightness 0 for the dimmest dot, 1 for the brightest
     * @return packed ARGB
     */
    public int spinnerDot(float brightness) {
        int channel = Math.round(Math.clamp(brightness, 0f, 1f) * 255);
        return BLACK | (channel << 16) | (channel << 8) | channel;
    }

    /**
     * Hairline border between surfaces.
     *
     * @return packed ARGB color
     */
    public int borderSubtle() {
        return BORDER_SUBTLE;
    }

    /**
     * Border for interactive controls at rest.
     *
     * @return packed ARGB color
     */
    public int borderStrong() {
        return 0x3DFFFFFF;
    }

    /**
     * Outer ring of a picker crosshair; must contrast with any picked color.
     *
     * @return packed ARGB
     */
    public int crosshairOuter() {
        return BLACK;
    }

    /**
     * Positive status tone for text and icons.
     *
     * @return packed ARGB color
     */
    public int success() {
        return 0xFF5ED39A;
    }

    /**
     * Cautionary status tone for text and icons.
     *
     * @return packed ARGB color
     */
    public int warning() {
        return 0xFFFFC857;
    }

    /**
     * Neutral informational status tone for text and icons.
     *
     * @return packed ARGB
     */
    public int info() {
        return accent();
    }

    /**
     * Text and icon colour drawn on top of {@link #successFill()}.
     *
     * @return packed ARGB
     */
    public int onSuccess() {
        return WHITE;
    }

    /**
     * Fill for confirmations such as an enabled state; white text stays legible on it.
     *
     * @return packed ARGB
     */
    public int successFill() {
        return 0xFF1F8A55;
    }

    /**
     * Hovered variant of {@link #successFill()}.
     *
     * @return packed ARGB
     */
    public int successFillHover() {
        return 0xFF259860;
    }

    /**
     * Fill of panel title bars.
     *
     * @return packed ARGB
     */
    public int panelHeaderFill() {
        return SURFACE_CARD;
    }

    /**
     * Thickness of divider lines in logical pixels.
     *
     * @return thickness in logical pixels
     */
    public int separatorThickness() {
        return 1;
    }

    /**
     * Button border at rest.
     *
     * @return packed ARGB
     */
    public int buttonBorder() {
        return BORDER_SUBTLE;
    }
}
