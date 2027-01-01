package cc.fascinated.fascinatedutils.platform.gui.text;

import cc.fascinated.fascinatedutils.renderer.text.atlas.TextCaches;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine.InkBounds;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;
import org.joml.Matrix3x2f;

import java.util.Objects;

/**
 * Retains a native component so game-authored formatting survives measurement and drawing.
 */
public class MinecraftTextLine implements TextLine {
    @Getter
    private final Component contents;
    private final TextCaches caches;
    private int widthGeneration = -1;
    private int cachedWidth;
    private Language plainLanguage;
    private String plain;
    private FormattedCharSequence drawSequence;
    private boolean stableGlyphs;
    private int drawGeneration = -1;
    private int drawX;
    private int drawY;
    private int drawColor;
    private boolean drawShadow;
    private GuiTextRenderState drawState;

    public MinecraftTextLine(Component contents) {
        this(contents, null);
    }

    public MinecraftTextLine(Component contents, TextCaches caches) {
        this.contents = contents;
        this.caches = caches;
    }

    @Override
    public int width() {
        if (caches == null) {
            return Minecraft.getInstance().font.width(contents);
        }
        int generation = caches.generation();
        if (widthGeneration != generation) {
            cachedWidth = Minecraft.getInstance().font.width(contents);
            widthGeneration = generation;
        }
        return cachedWidth;
    }

    /**
     * Submits text at the native glyph origin. Vanilla prepares and clips the glyphs in the render state; a
     * subsequent submission can reuse that state when its inputs match and its glyphs do not animate.
     *
     * @param graphics the current graphics extractor
     * @param positionX the glyph origin on the horizontal axis
     * @param positionY the glyph origin on the vertical axis
     * @param color the glyph color with alpha applied
     * @param shadow whether to draw the vanilla shadow
     */
    public void submit(GuiGraphicsExtractor graphics, int positionX, int positionY, int color, boolean shadow) {
        FormattedCharSequence sequence = contents.getVisualOrderText();
        if (caches == null) {
            graphics.text(Minecraft.getInstance().font, sequence, positionX, positionY, color, shadow);
            return;
        }
        int generation = caches.generation();
        if (drawSequence != sequence || drawGeneration != generation) {
            drawSequence = sequence;
            drawGeneration = generation;
            drawState = null;
            stableGlyphs = sequence.accept((glyphIndex, style, codePoint) -> !style.isObfuscated());
        }
        if (!stableGlyphs) {
            graphics.text(Minecraft.getInstance().font, sequence, positionX, positionY, color, shadow);
            return;
        }
        ScreenRectangle scissor = graphics.scissorStack.peek();
        Matrix3x2f pose = graphics.pose();
        if (drawState == null || drawX != positionX || drawY != positionY || drawColor != color || drawShadow != shadow
                || !drawState.pose.equals(pose, 0f) || !Objects.equals(drawState.scissor, scissor)) {
            drawX = positionX;
            drawY = positionY;
            drawColor = color;
            drawShadow = shadow;
            drawState = new GuiTextRenderState(Minecraft.getInstance().font, sequence, new Matrix3x2f(pose),
                    positionX, positionY, color, 0, shadow, false, scissor);
        }
        graphics.guiRenderState.addText(drawState);
    }

    @Override
    public @Nullable InkBounds inkBounds() {
        Font.PreparedText prepared = Minecraft.getInstance().font.prepareText(contents.getVisualOrderText(), 0f, 0f, 0, false, false, 0);
        ScreenRectangle bounds = prepared.bounds();
        if (bounds == null) {
            return null;
        }
        return new InkBounds(bounds.left(), bounds.top(), bounds.right(), bounds.bottom());
    }

    @Override
    public String plain() {
        Language language = Language.getInstance();
        if (plainLanguage != language) {
            plain = contents.getString();
            plainLanguage = language;
        }
        return plain;
    }
}
