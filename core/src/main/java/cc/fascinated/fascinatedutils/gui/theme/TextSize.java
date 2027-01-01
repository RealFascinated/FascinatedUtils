package cc.fascinated.fascinatedutils.gui.theme;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The text sizes of the mod's screens, each relative to body text.
 */
@Getter
@RequiredArgsConstructor
public enum TextSize {
    /**
     * Headings above groups of rows.
     */
    HEADING(0.8f),
    /**
     * Secondary text and controls, such as filters, counts and captions.
     */
    SMALL(0.87f),
    /**
     * Labels inside dense controls, such as inputs, slider values and module names.
     */
    COMPACT(0.94f),
    /**
     * Setting names, buttons and everything else without a reason to differ.
     */
    BODY(1f),
    /**
     * Page titles.
     */
    TITLE(1.26f),
    /**
     * The mod name in the settings window.
     */
    BRAND(1.4f);

    private final float scale;
}
