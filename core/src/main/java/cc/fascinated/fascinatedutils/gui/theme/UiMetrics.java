package cc.fascinated.fascinatedutils.gui.theme;

import lombok.experimental.UtilityClass;

/**
 * Shared spacing, sizing and rounding tokens in logical UI pixels, so every screen uses the same rhythm.
 *
 * <p>Spacing follows a 4px scale. Buttons and inputs are {@link #CONTROL_HEIGHT} tall, controls inside rows
 * are {@link #COMPACT_CONTROL_HEIGHT} tall.</p>
 */
@UtilityClass
public class UiMetrics {

    /**
     * Tight spacing between closely related items, such as chips in a row or icon and label.
     */
    public static final int SPACE_XS = 4;

    /**
     * Default spacing between siblings and the inner padding of windows and controls.
     */
    public static final int SPACE_SM = 8;

    /**
     * Spacing between groups of content, such as setting sections.
     */
    public static final int SPACE_MD = 12;

    /**
     * Height of every button, input, chip and icon button.
     */
    public static final int CONTROL_HEIGHT = 30;

    /**
     * Height of buttons that sit inside rows and of filter chips.
     */
    public static final int COMPACT_CONTROL_HEIGHT = 26;

    /**
     * Height of the header bar of a window.
     */
    public static final int BAR_HEIGHT = 58;

    /**
     * Height of a clickable or static list row: modules, profiles and waypoints.
     */
    public static final int LIST_ROW_HEIGHT = 45;

    /**
     * Space between two list rows.
     */
    public static final int LIST_ROW_GAP = 10;

    /**
     * Inner padding at the left and right of a list row.
     */
    public static final int LIST_ROW_PADDING = 12;

    /**
     * Width of the search box in a window header.
     */
    public static final int SEARCH_WIDTH = 176;

    /**
     * Side length of the colour swatch next to a hex button.
     */
    public static final int SWATCH_SIZE = 12;

    /**
     * Corner radius of the colour swatch.
     */
    public static final int SWATCH_RADIUS = 3;

    /**
     * Corner radius of cards, buttons and inputs.
     */
    public static final int RADIUS = 5;

    /**
     * Corner radius of setting group cards, which are rounder than other surfaces.
     */
    public static final int CARD_RADIUS = 7;

    /**
     * Corner radius of glass windows.
     */
    public static final int PANEL_RADIUS = 9;

    /**
     * Horizontal inner padding of text inputs.
     */
    public static final int INPUT_PAD_X = 10;

    /**
     * Vertical inner padding of text inputs.
     */
    public static final int INPUT_PAD_Y = 5;

    /**
     * Gap between an icon and its label.
     */
    public static final int ICON_GAP = 6;

    /**
     * Width of a dialog footer button.
     */
    public static final int DIALOG_BUTTON_WIDTH = 96;

    /**
     * Corner radius of toasts.
     */
    public static final int TOAST_RADIUS = 8;

    /**
     * Height of card title bars and footers; leaves {@link #SPACE_XS} around a control on every side.
     */
    public static final int HEADER_HEIGHT = CONTROL_HEIGHT + 2 * SPACE_XS;

    /**
     * Corner radius of checkboxes.
     */
    public static final int CHECKBOX_RADIUS = 4;

    /**
     * Inset of card content from the card edge.
     */
    public static final int CARD_INSET = 12;
}
