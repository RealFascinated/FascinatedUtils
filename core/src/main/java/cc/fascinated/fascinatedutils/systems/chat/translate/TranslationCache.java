package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Remembers translation results so a message that repeats does not call the translation server again. Holds results until
 * their estimated memory reaches {@link #CAPACITY_BYTES}, then evicts the least recently used one first. Results are stored
 * from HTTP client threads, so every method is synchronized.
 */
public class TranslationCache {
    /**
     * The most memory, in estimated bytes, the stored results may take.
     */
    public static final long CAPACITY_BYTES = 5L * 1024 * 1024;
    /**
     * The bytes a Java string character takes in memory.
     */
    private static final long BYTES_PER_CHARACTER = 2;
    /**
     * The estimated bookkeeping cost of one entry beyond its text: the map node, the key and the optional wrapper.
     */
    private static final long ENTRY_OVERHEAD_BYTES = 64;

    private final Map<Key, Optional<TranslationResult.Translated>> entries = new LinkedHashMap<>(16, 0.75F, true);
    private long estimatedBytes;

    /**
     * Looks up a result that was stored for a message and target language.
     *
     * @param target the language the message was translated into
     * @param format the markup the message was sent in
     * @param text   the message that was translated, as it was sent
     * @return the stored result, where an empty inner optional means the server found nothing to show; the outer optional is
     * empty when nothing is stored
     */
    public synchronized Optional<Optional<TranslationResult.Translated>> find(TranslationLanguage target, TranslationFormat format, String text) {
        return Optional.ofNullable(entries.get(new Key(target, format, text)));
    }

    /**
     * Stores the result of a successful translation request, evicting the least recently used results while the estimated
     * memory is over {@link #CAPACITY_BYTES}.
     *
     * @param target      the language the message was translated into
     * @param format      the markup the message was sent in
     * @param text        the message that was translated, as it was sent
     * @param translation the translation with the language it was detected as, or empty when the translation should not be shown
     */
    public synchronized void store(TranslationLanguage target, TranslationFormat format, String text, Optional<TranslationResult.Translated> translation) {
        Key key = new Key(target, format, text);
        Optional<TranslationResult.Translated> previousTranslation = entries.put(key, translation);
        if (previousTranslation != null) {
            estimatedBytes -= estimateBytes(key, previousTranslation);
        }
        estimatedBytes += estimateBytes(key, translation);
        evictOverCapacity();
    }

    /**
     * The number of results currently stored.
     *
     * @return the stored result count
     */
    public synchronized int size() {
        return entries.size();
    }

    /**
     * The estimated memory the stored results take.
     *
     * @return the estimated size in bytes
     */
    public synchronized long estimatedBytes() {
        return estimatedBytes;
    }

    /**
     * Removes the least recently used results until the estimated memory is back within {@link #CAPACITY_BYTES}.
     */
    private void evictOverCapacity() {
        Iterator<Map.Entry<Key, Optional<TranslationResult.Translated>>> iterator = entries.entrySet().iterator();
        while (estimatedBytes > CAPACITY_BYTES && iterator.hasNext()) {
            Map.Entry<Key, Optional<TranslationResult.Translated>> eldestEntry = iterator.next();
            estimatedBytes -= estimateBytes(eldestEntry.getKey(), eldestEntry.getValue());
            iterator.remove();
        }
    }

    /**
     * Estimates the memory one stored result takes, counting the message, the translation and the detected language code at two
     * bytes per character.
     *
     * @param key         the message and language the result is stored under
     * @param translation the stored result
     * @return the estimated size in bytes
     */
    private static long estimateBytes(Key key, Optional<TranslationResult.Translated> translation) {
        long translationCharacters = translation
                .map((translated) -> translated.text().length() + (translated.sourceCode() == null ? 0 : translated.sourceCode().length()))
                .orElse(0);
        return (key.text().length() + translationCharacters) * BYTES_PER_CHARACTER + ENTRY_OVERHEAD_BYTES;
    }

    /**
     * The identity of a cached result: the message and the language it was translated into.
     *
     * @param target the language the message was translated into
     * @param format the markup the message was sent in, so a plain message and its HTML form never share a result
     * @param text   the message that was translated, as it was sent
     */
    private record Key(TranslationLanguage target, TranslationFormat format, String text) {
    }
}
