package cc.fascinated.fascinatedutils.platform.gui.screen;

/**
 * Exposes window dimensions and pointer state.
 */
public interface WindowMetrics {
    /**
     * Reads the framebuffer width.
     *
     * @return the framebuffer width in pixels
     */
    int framebufferWidth();

    /**
     * Reads the framebuffer height.
     *
     * @return the framebuffer height in pixels
     */
    int framebufferHeight();

    /**
     * Reads the GUI scale factor.
     *
     * @return the GUI scale factor
     */
    int guiScale();

    /**
     * Reads the scaled GUI width.
     *
     * @return the scaled GUI width in GUI units
     */
    int guiScaledWidth();

    /**
     * Reads the scaled GUI height.
     *
     * @return the scaled GUI height in GUI units
     */
    int guiScaledHeight();

    /**
     * Reads the horizontal pointer position.
     *
     * @return the horizontal position in window coordinates
     */
    double pointerX();

    /**
     * Reads the vertical pointer position.
     *
     * @return the vertical position in window coordinates
     */
    double pointerY();

    /**
     * Checks pointer capture.
     *
     * @return whether the client has grabbed the pointer
     */
    boolean pointerGrabbed();
}
