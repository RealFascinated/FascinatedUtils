package cc.fascinated.fascinatedutils.renderer.text.render;

import cc.fascinated.fascinatedutils.platform.gui.text.AdventureText;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.renderer.text.atlas.AbstractGlyphAtlas;
import cc.fascinated.fascinatedutils.renderer.text.atlas.GlyphAtlas;
import cc.fascinated.fascinatedutils.renderer.text.atlas.TextCaches;
import cc.fascinated.fascinatedutils.renderer.text.atlas.TextVariant;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.platform.modcommon.MinecraftClientAudiences;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;

import static net.minecraft.network.chat.Component.literal;

/**
 * Resolves authored text and caches GUI measurements on the render thread.
 */
@Slf4j
public class MinecraftTextService implements TextService {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private final TextCaches caches = new TextCaches();
    @Getter
    private final VanillaTextRenderer textRenderer = new VanillaTextRenderer();

    /**
     * Parses MiniMessage into a component. Results, including the literal fallback for unparsable text, are cached.
     *
     * @param miniMessageText MiniMessage source; null is treated as empty
     * @return the parsed text handle
     */
    @Override
    public TextLine miniMessage(String miniMessageText) {
        String source = miniMessageText == null ? "" : miniMessageText;
        MinecraftTextLine cached = caches.miniMessage(source);
        if (cached != null) {
            return cached;
        }
        MinecraftTextLine line;
        ProfilerFiller profiler = Profiler.get();
        profiler.push("parseMiniMessage");
        try {
            line = new MinecraftTextLine(MinecraftClientAudiences.of().asNative(MINI_MESSAGE.deserialize(source)), caches);
        }
        catch (Exception exception) {
            log.debug("MiniMessage parse failed for UI text \"{}\", falling back to literal", source, exception);
            line = new MinecraftTextLine(literal(source), caches);
        }
        finally {
            profiler.pop();
        }
        caches.putMiniMessage(source, line);
        return line;
    }

    @Override
    public TextLine component(Component component) {
        return AdventureText.line(component);
    }

    @Override
    public int lineHeight(boolean guiFont) {
        if (guiFont) {
            return AbstractGlyphAtlas.LINE_HEIGHT;
        }
        return Math.max(1, textRenderer.lineHeight());
    }

    @Override
    public void clearCaches() {
        caches.clear();
    }

    public FormattedCharSequence literalSequence(TextVariant variant, String text) {
        return caches.literal(variant, text);
    }

    /**
     * Measures a literal string using the selected GUI font and weight.
     * Results are cached because layout re-measures the same labels every frame.
     *
     * @param text the text to measure
     * @param bold whether the text is bold
     * @param guiFont whether to prefer the mod GUI font
     * @return the width in logical pixels, at least one
     */
    @Override
    public int width(String text, boolean bold, boolean guiFont) {
        String plainText = text == null ? "" : text;
        TextVariant variant = TextVariant.of(guiFont, bold);
        Integer cachedWidth = caches.width(variant, plainText);
        if (cachedWidth != null) {
            return cachedWidth;
        }
        int width;
        GlyphAtlas atlas = guiFont ? GlyphAtlas.get(bold) : null;
        if (atlas != null && atlas.canRender(plainText)) {
            width = Math.max(1, Mth.ceil(atlas.measure(plainText)));
        }
        else {
            // Strings the atlas cannot draw are measured as the vanilla sequence drawn at the GUI font size.
            int vanillaWidth = textRenderer.width(caches.literal(variant, plainText));
            width = guiFont ? Mth.ceil(vanillaWidth * AbstractGlyphAtlas.VANILLA_FALLBACK_SCALE) : vanillaWidth;
        }
        caches.putWidth(variant, plainText, width);
        return width;
    }
}
