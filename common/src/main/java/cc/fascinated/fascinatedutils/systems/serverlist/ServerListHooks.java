package cc.fascinated.fascinatedutils.systems.serverlist;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.platform.chat.TranslatedTooltip;
import cc.fascinated.fascinatedutils.platform.gui.text.AdventureText;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.TranslationModule;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The server list behaviour: the description of each server is translated line by line through the translation module. The
 * server list redraws every frame, so a translation that arrives shows up on the next frame without a refresh. A row whose
 * description is shown translated gets a small globe beside it, with a tooltip holding the original description. The server
 * list mixins only hook the vanilla draw calls and delegate here, so the behaviour is written once for every game version.
 */
public class ServerListHooks {
    /** Side length in pixels of the translated indicator. */
    private static final int INDICATOR_SIZE = 9;
    /** Gap in pixels between the left edge of a row and the translated indicator drawn outside it. */
    private static final int INDICATOR_GAP = 7;
    /** Grey tint of the indicator, the same grey the server list uses for its secondary text. */
    private static final int INDICATOR_TINT = 0xFF808080;
    /** Translation key of the label the indicator's tooltip starts with. */
    private static final String TRANSLATED_TOOLTIP_KEY = "alumite.module.translation.server_list.translated_tooltip";

    /** Canvas the indicator is drawn on, created on first use because the text service is not ready when the class loads. */
    private @Nullable Renderer2D indicatorCanvas;

    /**
     * Translates the description the server list is about to wrap and draw. The ping's stored description is not changed.
     * A translated description has each of its lines clipped to one row, because only two rows are drawn and a translation
     * that wraps its first line would push the second line out of view.
     *
     * @param font     the font the description is drawn with, used to measure and clip the translated lines
     * @param motd     the description as the game sent it, which may be plain text or a styled component
     * @param rowWidth the width in pixels of one row of the description
     * @return the description to draw, which is the game's description when it has no translated lines
     */
    public FormattedText translatedMotd(Font font, FormattedText motd, int rowWidth) {
        MinecraftTextLine translated = translatedLine(motd);
        if (translated == null) {
            return motd;
        }
        return clipEachLineToOneRow(font, translated.getContents(), rowWidth);
    }

    /**
     * Checks whether the description is shown translated, which is when translation changed it. Decides whether a row gets
     * the translated indicator.
     *
     * @param motd the description as the game sent it
     * @return true when the description shown in the server list differs from the game's description
     */
    public boolean isTranslated(FormattedText motd) {
        return translatedLine(motd) != null;
    }

    /**
     * Returns the canvas the translated indicator draws on, created on first use. The caller rebinds it to the row's draw
     * context before drawing.
     *
     * @return the indicator canvas
     */
    public Renderer2D indicatorCanvas() {
        if (indicatorCanvas == null) {
            indicatorCanvas = new Renderer2D(AlumiteRuntime.INSTANCE.getTextService());
        }
        return indicatorCanvas;
    }

    /**
     * Draws the translated indicator just left of a row, vertically centred on the row's content. It is drawn as a GUI sprite
     * rather than a texture, because the sprite path samples the atlas with nearest filtering and the texture path samples
     * linearly, which blurs the 9x9 icon.
     *
     * @param canvas        the canvas bound to the row's draw context
     * @param contentX      the left edge of the row's content
     * @param contentY      the top edge of the row's content
     * @param contentHeight the height of the row's content
     */
    public void drawIndicator(Renderer2D canvas, int contentX, int contentY, int contentHeight) {
        canvas.sprite(ModUiTextures.TRANSLATE.sprite(), indicatorX(contentX), indicatorY(contentY, contentHeight), INDICATOR_SIZE, INDICATOR_SIZE, INDICATOR_TINT);
    }

    /**
     * Checks whether the mouse is over the translated indicator, which decides whether its tooltip shows.
     *
     * @param contentX      the left edge of the row's content
     * @param contentY      the top edge of the row's content
     * @param contentHeight the height of the row's content
     * @param mouseX        the mouse x position in pixels
     * @param mouseY        the mouse y position in pixels
     * @return true when the mouse is inside the indicator's bounds
     */
    public boolean isIndicatorHovered(int contentX, int contentY, int contentHeight, int mouseX, int mouseY) {
        int indicatorLeft = indicatorX(contentX);
        int indicatorTop = indicatorY(contentY, contentHeight);
        return mouseX >= indicatorLeft && mouseX < indicatorLeft + INDICATOR_SIZE
            && mouseY >= indicatorTop && mouseY < indicatorTop + INDICATOR_SIZE;
    }

    /**
     * Builds the indicator's tooltip: the translated header, a blank line, then each line of the original description, so the
     * player can read what the server actually sent.
     *
     * @param font the font the tooltip is drawn with, used to split the tooltip into lines
     * @param motd the description as the game sent it, before translation
     * @return the tooltip lines
     */
    public List<FormattedCharSequence> translatedTooltip(Font font, FormattedText motd) {
        FormattedText tooltip = FormattedText.composite(List.<FormattedText>of(
                TranslatedTooltip.header(Component.translatable(TRANSLATED_TOOLTIP_KEY)),
                FormattedText.of("\n\n"),
                motd
        ));
        // An unbounded width splits the tooltip only at its own line breaks, so the original is never re-wrapped.
        return font.split(tooltip, Integer.MAX_VALUE);
    }

    /**
     * Translates a description line by line through the translation module.
     *
     * @param motd the description as the game sent it
     * @return the translated line, or null when the description is not a component, the translation module is unavailable,
     * or translation changed nothing
     */
    private @Nullable MinecraftTextLine translatedLine(FormattedText motd) {
        if (!(motd instanceof Component motdComponent)) {
            return null;
        }
        Optional<TranslationModule> translationModuleOptional = ModuleRegistry.INSTANCE.getModule(TranslationModule.class);
        if (translationModuleOptional.isEmpty()) {
            return null;
        }
        TextLine original = new MinecraftTextLine(motdComponent);
        TextLine translated = AdventureText.translate(original, translationModuleOptional.get()::translateServerMotd);
        if (translated == original) {
            return null;
        }
        return (MinecraftTextLine) translated;
    }

    /**
     * Clips every logical line of a description to one row and joins them back with line breaks, so each line draws on exactly
     * one row of the server list. Styles and leading spaces are kept.
     *
     * @param font     the font the description is drawn with
     * @param text     the translated description, whose lines are separated by line breaks
     * @param rowWidth the width in pixels of one row
     * @return the clipped description
     */
    private FormattedText clipEachLineToOneRow(Font font, FormattedText text, int rowWidth) {
        List<FormattedText> lines = font.getSplitter().splitLines(text, Integer.MAX_VALUE, Style.EMPTY);
        List<FormattedText> parts = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            if (index > 0) {
                parts.add(FormattedText.of("\n"));
            }
            parts.add(font.substrByWidth(lines.get(index), rowWidth));
        }
        return FormattedText.composite(parts);
    }

    /**
     * Returns the left edge of the translated indicator, which sits just outside the row.
     *
     * @param contentX the left edge of the row's content
     * @return the indicator's left edge in pixels
     */
    private int indicatorX(int contentX) {
        return contentX - INDICATOR_GAP - INDICATOR_SIZE;
    }

    /**
     * Returns the top edge of the translated indicator, centred vertically on the row's content.
     *
     * @param contentY      the top edge of the row's content
     * @param contentHeight the height of the row's content
     * @return the indicator's top edge in pixels
     */
    private int indicatorY(int contentY, int contentHeight) {
        return contentY + (contentHeight - INDICATOR_SIZE) / 2;
    }
}
