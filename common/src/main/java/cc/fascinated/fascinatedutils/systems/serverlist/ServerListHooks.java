package cc.fascinated.fascinatedutils.systems.serverlist;

import cc.fascinated.fascinatedutils.platform.gui.text.AdventureText;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.TranslationModule;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The server list behaviour: the description of each server is translated line by line through the translation module. The
 * server list redraws every frame, so a translation that arrives shows up on the next frame without a refresh. The server list
 * mixins only hook the vanilla draw call and delegate here, so the behaviour is written once for every game version.
 */
public class ServerListHooks {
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
        if (!(motd instanceof Component motdComponent)) {
            return motd;
        }
        Optional<TranslationModule> translationModuleOptional = ModuleRegistry.INSTANCE.getModule(TranslationModule.class);
        if (translationModuleOptional.isEmpty()) {
            return motd;
        }
        TextLine original = new MinecraftTextLine(motdComponent);
        TextLine translated = AdventureText.translate(original, translationModuleOptional.get()::translateServerMotd);
        if (translated == original) {
            return motd;
        }
        return clipEachLineToOneRow(font, ((MinecraftTextLine) translated).getContents(), rowWidth);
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
}
