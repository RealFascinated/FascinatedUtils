package cc.fascinated.fascinatedutils.platform.input;

/**
 * Registers keybinds whose handles remain valid for the client lifetime.
 */
public interface Keybinds {
    /**
     * Registers a keybind with a named default.
     *
     * @param translationKey the keybind label translation key
     * @param defaultName the stable name of the default input
     * @return the registered binding handle
     */
    BindingHandle register(String translationKey, String defaultName);
}
