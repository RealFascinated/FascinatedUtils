package cc.fascinated.fascinatedutils.renderer.text.atlas;

import cc.fascinated.fascinatedutils.common.collection.LRUCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Bounded caches for text measuring and conversion, used on the render thread only. Widths and visual-order sequences
 * are kept per {@link TextVariant}; everything that depends on the font is dropped when the font instance or a font
 * option ({@code forceUnicodeFont}, {@code japaneseGlyphVariants}) changes.
 */
public class TextCaches {
    private static final int CACHE_LIMIT = 2048;
    private final LRUCache<String, Integer>[] widths = newCaches();
    private final LRUCache<String, FormattedCharSequence>[] sequences = newCaches();
    private final LRUCache<String, MinecraftTextLine> miniMessageLines = new LRUCache<>(CACHE_LIMIT);
    private int generation;
    @Nullable
    private Font cachedFont;
    private int cachedFontOptionsKey;

    @SuppressWarnings("unchecked")
    private static <V> LRUCache<String, V>[] newCaches() {
        LRUCache<String, V>[] caches = new LRUCache[TextVariant.values().length];
        for (int index = 0; index < caches.length; index++) {
            caches[index] = new LRUCache<>(CACHE_LIMIT);
        }
        return caches;
    }

    /**
     * Looks up a measured width.
     *
     * @param variant the style the text is measured in
     * @param text    the text
     * @return the cached width, or null when not measured since the last font change
     */
    @Nullable
    public Integer width(TextVariant variant, String text) {
        validate();
        return widths[variant.ordinal()].get(text);
    }

    /**
     * Stores a measured width.
     *
     * @param variant the style the text was measured in
     * @param text    the text
     * @param width   the measured width
     */
    public void putWidth(TextVariant variant, String text, int width) {
        widths[variant.ordinal()].put(text, width);
    }

    /**
     * Returns the styled visual-order sequence for a literal string, building it on first use.
     *
     * @param variant the style to apply
     * @param text    the literal text
     * @return the sequence ready for drawing
     */
    public FormattedCharSequence literal(TextVariant variant, String text) {
        LRUCache<String, FormattedCharSequence> cache = sequences[variant.ordinal()];
        FormattedCharSequence sequence = cache.get(text);
        if (sequence == null) {
            sequence = FormattedCharSequence.forward(text, variant.style());
            cache.put(text, sequence);
        }
        return sequence;
    }

    /**
     * Returns the cached line for a mini-message source, or null when it has not been laid out yet.
     *
     * @param source the mini-message source text
     * @return the cached line, or null when missing
     */
    public MinecraftTextLine miniMessage(String source) {
        return miniMessageLines.get(source);
    }

    /**
     * Caches the laid-out line for a mini-message source so later lookups skip the layout.
     *
     * @param source the mini-message source text
     * @param line the laid-out line to cache
     */
    public void putMiniMessage(String source, MinecraftTextLine line) {
        miniMessageLines.put(source, line);
    }

    public int generation() {
        validate();
        return generation;
    }

    /**
     * Drops every cached width and sequence, for example after a language or resource reload.
     */
    public void clear() {
        for (LRUCache<String, Integer> cache : widths) {
            cache.clear();
        }
        for (LRUCache<String, FormattedCharSequence> cache : sequences) {
            cache.clear();
        }
        generation++;
    }

    private void validate() {
        Minecraft minecraft = Minecraft.getInstance();
        Options options = minecraft.options;
        int fontOptionsKey = (options.forceUnicodeFont().get() ? 1 : 0) | (options.japaneseGlyphVariants().get() ? 2 : 0);
        if (minecraft.font != cachedFont || fontOptionsKey != cachedFontOptionsKey) {
            cachedFont = minecraft.font;
            cachedFontOptionsKey = fontOptionsKey;
            clear();
        }
    }
}
