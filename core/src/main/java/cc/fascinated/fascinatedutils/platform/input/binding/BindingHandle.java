package cc.fascinated.fascinatedutils.platform.input.binding;

/**
 * Reads and updates a registered keybind.
 */
public interface BindingHandle {
    /**
     * Checks the current input state.
     *
     * @return whether the bound input is held
     */
    boolean isDown();

    /**
     * Changes the bound input.
     *
     * @param binding the input to bind
     */
    void bind(InputBinding binding);

    /**
     * Reads the localized label for the bound input.
     *
     * @return the current input label
     */
    String label();

    /**
     * Compares the current and default inputs.
     *
     * @return whether the current input is the default
     */
    boolean isDefault();

    /**
     * Restores the registered default input.
     */
    void reset();
}
