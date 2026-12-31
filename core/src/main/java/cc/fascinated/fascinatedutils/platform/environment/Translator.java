package cc.fascinated.fascinatedutils.platform.environment;

/**
 * Provides localized strings and a generation for translation caches.
 */
public interface Translator {
    /**
     * Formats a localized string.
     *
     * @param key the translation key
     * @param arguments the format arguments
     * @return the localized text
     */
    String translate(String key, Object... arguments);

    /**
     * Checks the active translations for a key.
     *
     * @param key the translation key
     * @return whether the key has a translation
     */
    boolean has(String key);

    /**
     * Reads the generation, which changes when translations reload.
     *
     * @return the current translation generation
     */
    int generation();

    /**
     * Reads the active language.
     *
     * @return the current language code
     */
    String language();
}
