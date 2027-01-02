package cc.fascinated.fascinatedutils.platform.chat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * The globe that marks translated text and the header its tooltip starts with. Chat and the server list both use it, so a
 * translated line and a translated server description look the same. The globe is drawn with the mod's icon font, which is why
 * it is a glyph rather than a texture.
 */
public class TranslatedTooltip {
    /**
     * The globe glyph of the alumite icon font, which marks translated text.
     */
    public static final String GLOBE = "\uE000";
    /**
     * The font that draws the globe, defined by the mod's {@code assets/alumite/font/icons.json}.
     */
    public static final FontDescription GLOBE_FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("alumite", "icons"));

    /**
     * Builds the first line of a translated tooltip: the aqua globe followed by the grey label. The caller adds the blank line and
     * the original text after it.
     *
     * @param label the label that follows the globe, such as the language the text was translated from
     * @return the header line
     */
    public static MutableComponent header(MutableComponent label) {
        return Component.empty()
                .append(Component.literal(GLOBE).setStyle(Style.EMPTY.withFont(GLOBE_FONT).withColor(ChatFormatting.AQUA)))
                .append(Component.literal(" ").withStyle(ChatFormatting.GRAY))
                .append(label.withStyle(ChatFormatting.GRAY));
    }
}
