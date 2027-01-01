package cc.fascinated.fascinatedutils.gui.render;

import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.gui.core.TextLineLayout;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiCanvas;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * The GUI frame: owns the state that scopes drawing (the pose stack through the draw context, nested clips and the
 * alpha stack) and forwards drawing to {@link GuiCanvas}.
 *
 * <p>Every draw is submitted immediately with the pose, scissor and alpha in effect at the call, and vanilla layers
 * each element above whatever it overlaps, so paint order is simply call order. Nothing is deferred, which means
 * clips, transforms and alpha scopes can be popped right after the draws they wrap.
 *
 * <p>Instances are cheap to construct and may be rebound to a new draw context with {@link #rebind}.
 */
public class AlumiteGuiRenderer {
    private static final TextLineLayout GUI_FONT_WRAPPED_LINES = new TextLineLayout();
    private static final TextLineLayout VANILLA_FONT_WRAPPED_LINES = new TextLineLayout();
    private static final int INITIAL_STACK_DEPTH = 8;
    private static final int OPAQUE_WHITE_ARGB = 0xFFFFFFFF;
    private static final int CLIP_FLOATS = 4;
    private GuiCanvas canvas;
    private boolean guiFont;
    private final TextService textService;
    private float[] clipStack = new float[INITIAL_STACK_DEPTH * CLIP_FLOATS];
    private ClipRegion[] clipRegionCache;
    private int clipDepth;
    private float[] alphaStack = new float[INITIAL_STACK_DEPTH];
    private int alphaDepth;
    private int poseDepth;

    /**
     * Creates a renderer for the mod screen canvas.
     *
     * @param canvas the drawing target
     * @param guiFont whether literal text uses the mod's GUI font
     * @param textService the shared text layout service
     */
    public AlumiteGuiRenderer(GuiCanvas canvas, boolean guiFont, TextService textService) {
        this.canvas = canvas;
        this.guiFont = guiFont;
        this.textService = textService;
    }

    /**
     * Drops cached text widths and sequences so they are re-measured after a font or language reload.
     */
    public static void clearTextWidthCache() {
        GUI_FONT_WRAPPED_LINES.clearCache();
        VANILLA_FONT_WRAPPED_LINES.clearCache();
    }

    /**
     * Points this renderer at another draw context so one instance can serve many frames.
     *
     * @param canvas the drawing target for this frame
     * @param guiFont     whether literal text uses the mod's GUI font
     */
    public void rebind(GuiCanvas canvas, boolean guiFont) {
        this.canvas = canvas;
        this.guiFont = guiFont;
    }

    /**
     * @return the active UI theme
     */
    public UiTheme theme() {
        return UiTheme.get();
    }

    /**
     * Begins a frame: resets every stack and the click regions, maps the logical canvas onto the vanilla GUI area and
     * opens a root clip covering it. Starts a new draw stratum so layering only has to compare this frame's elements.
     *
     * @param logicalWidth  logical width of the canvas in pixels
     * @param logicalHeight logical height of the canvas in pixels
     * @param targetWidth width of the native drawing area
     * @param targetHeight height of the native drawing area
     */
    public void beginFrame(float logicalWidth, float logicalHeight, int targetWidth, int targetHeight) {
        clipDepth = 0;
        alphaDepth = 0;
        poseDepth = 0;
        float scaleX = targetWidth / Math.max(1f, logicalWidth);
        float scaleY = targetHeight / Math.max(1f, logicalHeight);

        canvas.beginStratum();
        canvas.pushIdentityScale(scaleX, scaleY);

        pushAlphaLayer(1f);
        pushClipLayer(0f, 0f, logicalWidth, logicalHeight);
    }

    /**
     * Ends the frame, closing any clip, transform or alpha scope the caller left open.
     */
    public void endFrame() {
        while (clipDepth > 0) {
            clipDepth--;
            canvas.popScissor();
        }
        while (poseDepth > 0) {
            poseDepth--;
            canvas.popTransform();
        }
        alphaDepth = 0;
        canvas.popTransform();
    }

    /**
     * Intersects the current clip with a region.
     *
     * @param clipRegion region in logical pixels
     */
    public void pushClip(ClipRegion clipRegion) {
        pushClip(clipRegion.positionX(), clipRegion.positionY(), clipRegion.width(), clipRegion.height());
    }

    /**
     * Intersects the current clip with a rectangle. The rectangle is rounded to whole logical pixels like fills, and the
     * draw context transforms it by the current pose, so geometry and text drawn under any transform are clipped the
     * same way.
     *
     * @param positionX left edge in logical pixels
     * @param positionY top edge in logical pixels
     * @param width     width in logical pixels
     * @param height    height in logical pixels
     */
    public void pushClip(float positionX, float positionY, float width, float height) {
        if (clipDepth == 0) {
            pushClipLayer(positionX, positionY, width, height);
            return;
        }
        int parent = (clipDepth - 1) * CLIP_FLOATS;
        float left = Math.max(positionX, clipStack[parent]);
        float top = Math.max(positionY, clipStack[parent + 1]);
        float right = Math.min(positionX + width, clipStack[parent] + clipStack[parent + 2]);
        float bottom = Math.min(positionY + height, clipStack[parent + 1] + clipStack[parent + 3]);
        pushClipLayer(left, top, Math.max(0f, right - left), Math.max(0f, bottom - top));
    }

    /**
     * Removes the most recent clip. The root clip stays until {@link #endFrame}.
     */
    public void popClip() {
        if (clipDepth <= 1) {
            return;
        }
        clipDepth--;
        canvas.popScissor();
    }

    /**
     * Multiplies the current alpha by a factor for geometry and text alike.
     *
     * @param alphaFactor multiplier in the range 0 to 1
     */
    public void pushAlpha(float alphaFactor) {
        pushAlphaLayer(alphaStack[alphaDepth - 1] * Math.clamp(alphaFactor, 0f, 1f));
    }

    /**
     * Restores the alpha from before the matching {@link #pushAlpha}.
     */
    public void popAlpha() {
        if (alphaDepth <= 1) {
            return;
        }
        alphaDepth--;
    }

    /**
     * Translates then scales everything drawn until {@link #popTransform}.
     *
     * @param translateX x offset in current units
     * @param translateY y offset in current units
     * @param scaleX     horizontal scale
     * @param scaleY     vertical scale
     */
    public void pushTransform(float translateX, float translateY, float scaleX, float scaleY) {
        canvas.pushTransform(translateX, translateY, scaleX, scaleY);
        poseDepth++;
    }

    /**
     * Ends the most recent {@link #pushTransform}.
     */
    public void popTransform() {
        popPose();
    }

    /**
     * Translates everything drawn until {@link #popTranslate}.
     *
     * @param offsetX x offset in current units
     * @param offsetY y offset in current units
     */
    public void pushTranslate(float offsetX, float offsetY) {
        pushTransform(offsetX, offsetY, 1f, 1f);
    }

    /**
     * Ends the most recent {@link #pushTranslate}.
     */
    public void popTranslate() {
        popPose();
    }

    public void drawRect(float positionX, float positionY, float width, float height, int argbColor) {
        drawVerticalGradient(positionX, positionY, width, height, argbColor, argbColor);
    }

    public void drawDottedOutline(float width, float height, float dotSize, float step, int argbColor) {
        canvas.dottedOutline(width, height, dotSize, step, withAlpha(argbColor));
    }

    public void drawBorder(float positionX, float positionY, float width, float height, float thickness, int argbColor) {
        canvas.border(positionX, positionY, width, height, thickness, withAlpha(argbColor));
    }

    public void drawRoundedRect(float positionX, float positionY, float width, float height, float cornerRadius, int argbColor) {
        fillRoundedRect(positionX, positionY, width, height, cornerRadius, argbColor, RectCornerRoundMask.ALL);
    }

    public void fillRoundedRect(float positionX, float positionY, float width, float height, float cornerRadius, int fillArgb, int cornerRoundMask) {
        int color = withAlpha(fillArgb);
        canvas.roundedRect(positionX, positionY, width, height, cornerRadius, color, color, cornerRoundMask, 0f);
    }

    /**
     * Draws a rounded rectangle shaded from one colour at the top to another at the bottom.
     *
     * @param positionX       the left edge in local units
     * @param positionY       the top edge in local units
     * @param width           the width in local units
     * @param height          the height in local units
     * @param cornerRadius    the corner radius in local units
     * @param topArgbColor    packed ARGB at the top edge
     * @param bottomArgbColor packed ARGB at the bottom edge
     */
    public void drawRoundedVerticalGradient(float positionX, float positionY, float width, float height, float cornerRadius, int topArgbColor, int bottomArgbColor) {
        canvas.roundedRect(positionX, positionY, width, height, cornerRadius, withAlpha(topArgbColor), withAlpha(bottomArgbColor), RectCornerRoundMask.ALL, 0f);
    }

    public void drawRoundedRectFrame(float positionX, float positionY, float width, float height, float cornerRadius, int borderArgbColor, int fillArgbColor, float borderThickness) {
        fillRoundedRect(positionX, positionY, width, height, cornerRadius, fillArgbColor, RectCornerRoundMask.ALL);
        fillRoundedRectBorderRing(positionX, positionY, width, height, cornerRadius, borderThickness, borderArgbColor, RectCornerRoundMask.ALL);
    }

    /**
     * Draws only an outer border band (no inner fill), for stacking on top of a separate rounded fill pass.
     *
     * @param positionX       logical left of the outer bounds
     * @param positionY       logical top of the outer bounds
     * @param width           logical width of the outer bounds
     * @param height          logical height of the outer bounds
     * @param cornerRadius    logical corner radius in pixels
     * @param ringStroke      band thickness in logical pixels; scales with the pose like the rectangle
     * @param borderArgb      packed ARGB tint for the ring
     * @param cornerRoundMask which corners are rounded
     */
    public void fillRoundedRectBorderRing(float positionX, float positionY, float width, float height, float cornerRadius, float ringStroke, int borderArgb, int cornerRoundMask) {
        if (ringStroke <= 0f) {
            return;
        }
        int color = withAlpha(borderArgb);
        canvas.roundedRect(positionX, positionY, width, height, cornerRadius, color, color, cornerRoundMask, ringStroke);
    }

    public void drawVerticalGradient(float positionX, float positionY, float width, float height, int topArgbColor, int bottomArgbColor) {
        canvas.fillRect(positionX, positionY, width, height, withAlpha(topArgbColor), withAlpha(bottomArgbColor));
    }

    public void drawText(String text, float positionX, float positionY, int argbColor, boolean shadow, boolean bold) {
        if (text == null || text.isEmpty()) {
            return;
        }
        canvas.text(text, positionX, positionY, withAlpha(argbColor), shadow, bold, guiFont);
    }

    /**
     * Draws text at a {@link TextSize}. Body size draws unscaled; any other size scales the whole run about its origin,
     * which is rounded to whole logical pixels first.
     *
     * @param text      the text to draw
     * @param positionX left origin in logical pixels
     * @param positionY layout line top in logical pixels
     * @param argbColor packed ARGB text color
     * @param shadow    whether to draw vanilla text shadow
     * @param bold      whether the text is bold
     * @param textSize  the size relative to body text
     */
    public void drawText(String text, float positionX, float positionY, int argbColor, boolean shadow, boolean bold, TextSize textSize) {
        if (textSize == TextSize.BODY) {
            drawText(text, positionX, positionY, argbColor, shadow, bold);
            return;
        }
        float scale = textSize.getScale();
        pushTransform(Math.round(positionX), Math.round(positionY), scale, scale);
        drawText(text, 0, 0, argbColor, shadow, bold);
        popTransform();
    }

    /**
     * Draws a prepared {@link TextLine} with the current text alpha applied.
     *
     * @param text      rich text to draw
     * @param positionX left origin in logical pixels
     * @param positionY layout line top in logical pixels
     * @param color     packed ARGB text color
     * @param shadow    whether to draw vanilla text shadow
     */
    public void drawTextLine(TextLine text, float positionX, float positionY, int color, boolean shadow) {
        canvas.text(text, positionX, positionY, withAlpha(color), shadow);
    }

    /**
     * Measures plain text width. Results are cached across frames because layout re-measures the same labels every
     * frame; the cache is dropped when the font or a font option changes, or when resources reload.
     *
     * @param text the text to measure
     * @param bold whether the text is measured bold
     * @return the width in logical pixels
     */
    public int measureTextWidth(String text, boolean bold) {
        return textService.width(text, bold, guiFont);
    }

    /**
     * Measures plain text width at a {@link TextSize}, rounded up so the scaled run never overlaps what follows it.
     *
     * @param text     the text to measure
     * @param bold     whether the text is measured bold
     * @param textSize the size relative to body text
     * @return the width in logical pixels
     */
    public int measureTextWidth(String text, boolean bold, TextSize textSize) {
        return (int) Math.ceil(measureTextWidth(text, bold) * textSize.getScale());
    }

    public int measureTextWidth(TextLine text) {
        return Math.max(1, text.width());
    }

    public int measureRichLiteralWidth(String text) {
        return textService.width(text, false, false);
    }

    public void drawRichLiteral(String text, float positionX, float positionY, int color, boolean shadow) {
        canvas.text(text, positionX, positionY, withAlpha(color), shadow, false, false);
    }

    /**
     * Soft-wraps literal text to a width using this renderer's font. Results are cached per font until
     * {@link #clearTextWidthCache()}.
     *
     * @param text     the text to wrap
     * @param maxWidth the available width in logical pixels
     * @param bold     whether the text is bold
     * @param maxLines the most lines to return; the last kept line gets an ellipsis when text was cut
     * @return the wrapped lines, unmodifiable
     */
    public List<String> wrapLines(String text, float maxWidth, boolean bold, int maxLines) {
        TextLineLayout layout = guiFont ? GUI_FONT_WRAPPED_LINES : VANILLA_FONT_WRAPPED_LINES;
        return layout.wrapLines(text, maxWidth, bold, maxLines, line -> textService.width(line, bold, guiFont));
    }

    /**
     * Height of one line of body text.
     *
     * @return the line height in logical pixels
     */
    public int fontHeight() {
        return fontHeight(TextSize.BODY);
    }

    /**
     * Runs an action with literal text measured and drawn in the vanilla font, then returns to the current font.
     *
     * @param action the layout or drawing to run
     */
    public void withVanillaFont(Runnable action) {
        boolean previousGuiFont = guiFont;
        guiFont = false;
        try {
            action.run();
        }
        finally {
            guiFont = previousGuiFont;
        }
    }

    /**
     * Height of one line at a {@link TextSize}.
     *
     * @param textSize the size relative to body text
     * @return the line height in logical pixels
     */
    public int fontHeight(TextSize textSize) {
        return Math.round(textService.lineHeight(guiFont) * textSize.getScale());
    }

    public void drawTexture(TextureRef textureId, float positionX, float positionY, float width, float height, int tintArgb) {
        canvas.texture(textureId, positionX, positionY, width, height, withAlpha(tintArgb));
    }

    /**
     * Draws the blurred frame behind a rounded rectangle, at the current alpha.
     *
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param width the width in local units
     * @param height the height in local units
     * @param cornerRadius the corner radius in local units
     */
    public void drawBackdrop(float positionX, float positionY, float width, float height, float cornerRadius) {
        canvas.backdrop(positionX, positionY, width, height, cornerRadius, withAlpha(OPAQUE_WHITE_ARGB));
    }

    public void drawRoundedTexture(TextureRef textureId, float positionX, float positionY, float width, float height, float cornerRadius, int tintArgb, float textureU0, float textureV0, float textureU1, float textureV1) {
        canvas.roundedTexture(textureId, positionX, positionY, width, height, cornerRadius, withAlpha(tintArgb), textureU0, textureV0, textureU1, textureV1);
    }

    public void drawSprite(SpriteRef spriteId, float positionX, float positionY, float width, float height, int tintArgb) {
        canvas.sprite(spriteId, positionX, positionY, width, height, withAlpha(tintArgb));
    }

    public void drawSprite(SpriteRef spriteId, int textureWidth, int textureHeight, int sourceX, int sourceY, float positionX, float positionY, float width, float height) {
        if (currentAlpha() <= 0f) {
            return;
        }
        canvas.spriteRegion(spriteId, textureWidth, textureHeight, sourceX, sourceY, positionX, positionY, width, height);
    }

    public int itemWidth(ItemIcon icon, int iconSize) {
        return canvas.itemWidth(icon, iconSize);
    }

    public void drawGuiItem(ItemIcon icon, float positionX, float positionY) {
        canvas.item(icon, Math.round(positionX), Math.round(positionY), currentAlpha());
    }

    /**
     * The current clip in whole logical pixels, for hit testing.
     *
     * @return the innermost clip, or null outside a frame
     */
    @Nullable
    public ClipRegion currentClip() {
        if (clipDepth == 0) {
            return null;
        }
        if (clipRegionCache == null || clipRegionCache.length < clipDepth) {
            clipRegionCache = new ClipRegion[clipStack.length / CLIP_FLOATS];
        }
        ClipRegion region = clipRegionCache[clipDepth - 1];
        if (region == null) {
            int base = (clipDepth - 1) * CLIP_FLOATS;
            int left = Math.round(clipStack[base]);
            int top = Math.round(clipStack[base + 1]);
            region = new ClipRegion(left, top, Math.round(clipStack[base] + clipStack[base + 2]) - left, Math.round(clipStack[base + 1] + clipStack[base + 3]) - top);
            clipRegionCache[clipDepth - 1] = region;
        }
        return region;
    }

    private void popPose() {
        if (poseDepth > 0) {
            poseDepth--;
            canvas.popTransform();
        }
    }

    private void pushClipLayer(float positionX, float positionY, float width, float height) {
        int base = clipDepth * CLIP_FLOATS;
        if (base + CLIP_FLOATS > clipStack.length) {
            clipStack = Arrays.copyOf(clipStack, clipStack.length * 2);
            clipRegionCache = null;
        }
        clipStack[base] = positionX;
        clipStack[base + 1] = positionY;
        clipStack[base + 2] = Math.max(0f, width);
        clipStack[base + 3] = Math.max(0f, height);
        if (clipRegionCache != null && clipDepth < clipRegionCache.length) {
            clipRegionCache[clipDepth] = null;
        }
        clipDepth++;
        // The draw context transforms the rectangle by the current pose and intersects it with the enclosing scissor,
        // so it is given in current units; both geometry and text read that one scissor.
        int left = Math.round(positionX);
        int top = Math.round(positionY);
        canvas.pushScissor(left, top, Math.max(left, Math.round(positionX + width)), Math.max(top, Math.round(positionY + height)));
    }

    private void pushAlphaLayer(float alphaFactor) {
        if (alphaDepth == alphaStack.length) {
            alphaStack = Arrays.copyOf(alphaStack, alphaStack.length * 2);
        }
        alphaStack[alphaDepth++] = alphaFactor;
    }

    private float currentAlpha() {
        return alphaDepth == 0 ? 1f : alphaStack[alphaDepth - 1];
    }

    private int withAlpha(int color) {
        float factor = currentAlpha();
        if (factor >= 0.999f) {
            return color;
        }
        int scaledAlpha = Math.clamp(Math.round((color >>> 24) * factor), 0, 255);
        return (color & 0x00FFFFFF) | (scaledAlpha << 24);
    }
}
