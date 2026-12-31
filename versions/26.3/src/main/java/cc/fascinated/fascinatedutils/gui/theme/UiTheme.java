package cc.fascinated.fascinatedutils.gui.theme;

import net.minecraft.util.Mth;

/**
 * Semantic color tokens for the Alumite UI, with the dark Alumite palette. Components read these instead of literals so
 * a restyle stays in one place. Surfaces are a violet-tinted neutral ramp (hue about 262 degrees, very low chroma) so the
 * purple accent belongs to the same family instead of sitting on top of a blue-grey. Each step is lighter than the last,
 * which carries elevation without borders or shadows. Contrast targets, measured on the panel and card surfaces: primary
 * text 14:1, secondary text 8:1, tertiary text 5:1, accent text 7.5:1, white on the accent fill 5:1, and accent fill
 * against the panel 4:1.
 */
public class UiTheme {
    private static final UiTheme INSTANCE = new UiTheme();

    private static final int PANEL = 0xF516151F;
    private static final int PANEL_HEADER = 0xFF1A1925;
    private static final int SURFACE_INPUT = 0xFF100F17;
    private static final int SURFACE_CARD = 0xFF1D1C28;
    private static final int SURFACE_RAISED = 0xFF262534;
    private static final int SURFACE_ACTIVE = 0xFF302F42;
    private static final int BORDER_SUBTLE = 0xFF2A2938;
    private static final int BORDER_CONTROL = 0xFF34334A;
    private static final int BORDER_STRONG = 0xFF3A394D;
    private static final int BORDER_HOVER = 0xFF47465F;
    private static final int ACCENT_LIGHT = 0xFFB3A0FF;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int DANGER_FILL = 0xFFC73A52;
    private static final int SUCCESS_FILL = 0xFF1F8A55;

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
     * Fill of panel title bars.
     *
     * @return packed ARGB
     */
    public int panelHeaderFill() {
        return PANEL_HEADER;
    }

    /**
     * Outline of windows and panels.
     *
     * @return packed ARGB
     */
    public int panelBorder() {
        return BORDER_SUBTLE;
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
     * Thickness of divider lines in logical pixels.
     *
     * @return thickness in logical pixels
     */
    public int separatorThickness() {
        return 1;
    }

    /**
     * Brand accent for text, icons and highlights.
     *
     * @return packed ARGB
     */
    public int accent() {
        return 0xFF7352E8;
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
     * Text and icon colour drawn on top of {@link #successFill()}.
     *
     * @return packed ARGB
     */
    public int onSuccess() {
        return WHITE;
    }

    /**
     * Fill of text inputs.
     *
     * @return packed ARGB
     */
    public int inputFill() {
        return SURFACE_INPUT;
    }

    /**
     * Border of text inputs at rest.
     *
     * @return packed ARGB
     */
    public int inputBorder() {
        return BORDER_CONTROL;
    }

    /**
     * Text caret color.
     *
     * @return packed ARGB
     */
    public int caret() {
        return ACCENT_LIGHT;
    }

    /**
     * Button fill at rest.
     *
     * @return packed ARGB
     */
    public int buttonFill() {
        return SURFACE_RAISED;
    }

    /**
     * Button fill while hovered.
     *
     * @return packed ARGB
     */
    public int buttonFillHover() {
        return SURFACE_ACTIVE;
    }

    /**
     * Button border at rest.
     *
     * @return packed ARGB
     */
    public int buttonBorder() {
        return BORDER_CONTROL;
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
        return 0xFFECEBF5;
    }

    /**
     * Secondary text color.
     *
     * @return packed ARGB
     */
    public int textMuted() {
        return 0xFFB6B4C8;
    }

    /**
     * Tertiary text color for hints and captions.
     *
     * @return packed ARGB
     */
    public int textSubtle() {
        return 0xFF9896AD;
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
     * Fill for confirmations such as an enabled state; white text stays legible on it.
     *
     * @return packed ARGB
     */
    public int successFill() {
        return SUCCESS_FILL;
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
     * Dimming layer behind popups and dialogs.
     *
     * @return packed ARGB
     */
    public int popupBackdropFill() {
        return 0xA6090810;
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
        return BORDER_STRONG;
    }

    /**
     * Accent fill while hovered. Keeps white text at 4.5:1 or better.
     *
     * @return packed ARGB color
     */
    public int accentHover() {
        return 0xFF7857EC;
    }

    /**
     * Content color on an accent fill.
     *
     * @return packed ARGB color
     */
    public int onAccent() {
        return WHITE;
    }

    /**
     * Keyboard focus ring.
     *
     * @return packed ARGB color
     */
    public int focusRing() {
        return ACCENT_LIGHT;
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
     * Outer ring of a picker crosshair; must contrast with any picked color.
     *
     * @return packed ARGB
     */
    public int crosshairOuter() {
        return BLACK;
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
        int channel = Math.round(Mth.clamp(brightness, 0f, 1f) * 255);
        return BLACK | (channel << 16) | (channel << 8) | channel;
    }
}
