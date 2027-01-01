package cc.fascinated.fascinatedutils.platform.gui.text;

/**
 * A laid-out line of styled text that can be cached and drawn by the platform.
 */
public interface TextLine {
    /**
     * Measures the laid-out line.
     *
     * @return the width in GUI units
     */
    int width();

    /**
     * Reads the text without styling.
     *
     * @return the plain text of the line
     */
    String plain();
}
