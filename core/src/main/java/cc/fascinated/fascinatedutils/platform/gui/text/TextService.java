package cc.fascinated.fascinatedutils.platform.gui.text;

import net.kyori.adventure.text.Component;

/**
 * Parses, measures and caches text on the render thread.
 */
public interface TextService {
    /**
     * Lays out a MiniMessage string.
     *
     * @param source the MiniMessage input
     * @return the laid-out text line
     */
    TextLine miniMessage(String source);

    /**
     * Lays out an Adventure component.
     *
     * @param component the component to lay out
     * @return the laid-out text line
     */
    TextLine component(Component component);

    /**
     * Measures literal text.
     *
     * @param text the literal text to measure
     * @param bold whether to measure bold glyphs
     * @param guiFont whether to prefer the GUI glyph atlas
     * @return the width in GUI units
     */
    int width(String text, boolean bold, boolean guiFont);

    /**
     * Reads the height of a single line.
     *
     * @param guiFont whether the line is set in the mod's GUI font rather than the vanilla font
     * @return the height in GUI units
     */
    int lineHeight(boolean guiFont);

    /**
     * Discards cached text layouts and measurements.
     */
    void clearCaches();
}
