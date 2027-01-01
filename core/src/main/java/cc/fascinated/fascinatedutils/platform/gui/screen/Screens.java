package cc.fascinated.fascinatedutils.platform.gui.screen;

/**
 * Navigates mod screens and manages their native text input.
 */
public interface Screens {
    void open(UiScreen screen);

    /**
     * Returns to whatever was open before this screen, including a vanilla screen.
     *
     * @param screen the active mod screen to close
     */
    void close(UiScreen screen);

    boolean isOpen(Class<? extends UiScreen> type);

    void setTextInputActive(Object owner, boolean active);
}
