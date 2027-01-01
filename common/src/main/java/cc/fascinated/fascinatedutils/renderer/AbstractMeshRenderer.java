package cc.fascinated.fascinatedutils.renderer;

import cc.fascinated.fascinatedutils.gui.render.RectCornerRoundMask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2f;

/**
 * Snaps GUI geometry to whole local units and hands each element to a version-specific submit hook. Every element is
 * submitted straight into the active GUI render state with the pose and scissor captured at call time, so paint order is
 * call order and vanilla sorts and merges elements that share a pipeline, scissor and texture setup.
 *
 * <p>Rectangles are snapped by rounding both edges, so a one unit line stays one unit and abutting rectangles never
 * overlap or leave a gap. Each version's {@code MeshRenderer} extends this class and implements the hooks with its
 * own vanilla element types.
 */
public abstract class AbstractMeshRenderer {
    private Matrix3x2f sharedPose;

    /**
     * The scissor in screen space that every element submitted right now is clipped to.
     *
     * @return the active scissor, or null when none is set
     */
    public abstract ScreenRectangle scissor();

    /**
     * An immutable copy of the current pose. Consecutive calls with an unchanged pose return the same instance.
     *
     * @return the shared pose copy; never mutate it
     */
    public Matrix3x2f pose() {
        Matrix3x2f live = livePose();
        Matrix3x2f cached = sharedPose;
        if (cached == null || cached.m00() != live.m00() || cached.m01() != live.m01() || cached.m10() != live.m10() || cached.m11() != live.m11() || cached.m20() != live.m20() || cached.m21() != live.m21()) {
            cached = new Matrix3x2f(live);
            sharedPose = cached;
        }
        return cached;
    }

    /**
     * Fills a rectangle with a vertical gradient. One unit lines are snapped to framebuffer pixels: at a fractional scale
     * they would otherwise cover a different number of pixel rows depending on where they land.
     *
     * @param positionX   local left
     * @param positionY   local top
     * @param width       local width
     * @param height      local height
     * @param colorTop    packed ARGB at the top edge
     * @param colorBottom packed ARGB at the bottom edge
     */
    public void fillRect(float positionX, float positionY, float width, float height, int colorTop, int colorBottom) {
        int left = Math.round(positionX);
        int top = Math.round(positionY);
        int right = Math.max(left + 1, Math.round(positionX + width));
        int bottom = Math.max(top + 1, Math.round(positionY + height));
        Matrix3x2f pose = pose();
        boolean line = right - left == 1 || bottom - top == 1;
        if (line && pose.m01() == 0f && pose.m10() == 0f) {
            int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
            Span horizontal = right - left == 1 ? Span.ofLine(left, pose.m00() * guiScale, pose.m20() * guiScale) : new Span(left, right);
            Span vertical = bottom - top == 1 ? Span.ofLine(top, pose.m11() * guiScale, pose.m21() * guiScale) : new Span(top, bottom);
            submitRoundedRect(horizontal.start(), vertical.start(), horizontal.end(), vertical.end(), colorTop, colorBottom, 0f, RectCornerRoundMask.NONE, 0f);
            return;
        }
        submitColoredRect(left, top, right, bottom, colorTop, colorBottom);
    }

    /**
     * Draws a square-cornered border inside the given rectangle.
     *
     * @param positionX local left
     * @param positionY local top
     * @param width     local width
     * @param height    local height
     * @param thickness requested thickness in local units; rounded, at least one
     * @param color     packed ARGB
     */
    public void border(float positionX, float positionY, float width, float height, float thickness, int color) {
        int left = Math.round(positionX);
        int top = Math.round(positionY);
        int right = Math.max(left + 1, Math.round(positionX + width));
        int bottom = Math.max(top + 1, Math.round(positionY + height));
        submitFrame(left, top, right, bottom, Math.max(1, Math.round(thickness)), color);
    }

    /**
     * Draws a dotted rectangle outline from the local origin.
     *
     * @param width   outline width in local units
     * @param height  outline height in local units
     * @param dotSize dot side length in local units
     * @param step    distance between dot starts in local units
     * @param color   packed ARGB
     */
    public void dottedOutline(float width, float height, float dotSize, float step, int color) {
        submitDottedOutline(Math.round(width), Math.round(height), Math.round(dotSize), Math.round(step), color);
    }

    /**
     * Draws a rounded rectangle, filled or as an outer ring.
     *
     * @param positionX    local left
     * @param positionY    local top
     * @param width        local width
     * @param height       local height
     * @param cornerRadius corner radius in local units
     * @param colorTop     packed ARGB at the top
     * @param colorBottom  packed ARGB at the bottom
     * @param cornerMask   which corners are rounded
     * @param ringStroke   ring thickness in local units, or 0 for a solid fill
     */
    public void roundedRect(float positionX, float positionY, float width, float height, float cornerRadius, int colorTop, int colorBottom, int cornerMask, float ringStroke) {
        if (cornerMask == RectCornerRoundMask.NONE || cornerRadius <= 0f) {
            if (ringStroke > 0f) {
                border(positionX, positionY, width, height, ringStroke, colorTop);
            }
            else {
                fillRect(positionX, positionY, width, height, colorTop, colorBottom);
            }
            return;
        }
        Snapped bounds = snapShape(positionX, positionY, width, height);
        submitRoundedRect(bounds.left(), bounds.top(), bounds.right(), bounds.bottom(), colorTop, colorBottom, cornerRadius, cornerMask, ringStroke);
    }

    /**
     * Draws a texture over a rectangle.
     *
     * @param textureSetup linearly filtered texture setup
     * @param positionX    local left
     * @param positionY    local top
     * @param width        local width
     * @param height       local height
     * @param tint         packed ARGB tint
     */
    public void texturedRect(TextureSetup textureSetup, float positionX, float positionY, float width, float height, int tint) {
        int left = Math.round(positionX);
        int top = Math.round(positionY);
        int right = Math.max(left + 1, Math.round(positionX + width));
        int bottom = Math.max(top + 1, Math.round(positionY + height));
        submitBlit(textureSetup, left, top, right, bottom, tint);
    }

    /**
     * Draws a sub-rectangle of a texture over a rounded rectangle with all corners rounded.
     *
     * @param textureSetup linearly filtered texture setup
     * @param positionX    local left
     * @param positionY    local top
     * @param width        local width
     * @param height       local height
     * @param cornerRadius corner radius in local units
     * @param tint         packed ARGB tint
     * @param textureU0    texture u at the left edge
     * @param textureV0    texture v at the top edge
     * @param textureU1    texture u at the right edge
     * @param textureV1    texture v at the bottom edge
     */
    public void roundedTexturedRect(TextureSetup textureSetup, float positionX, float positionY, float width, float height, float cornerRadius, int tint, float textureU0, float textureV0, float textureU1, float textureV1) {
        Snapped bounds = snapShape(positionX, positionY, width, height);
        submitRoundedTexturedRect(textureSetup, bounds.left(), bounds.top(), bounds.right(), bounds.bottom(), cornerRadius, tint, textureU0, textureV0, textureU1, textureV1);
    }

    /**
     * Submits a run of glyph quads as one element.
     *
     * @param textureSetup atlas texture setup
     * @param glyphs       packed glyph quads, see {@code GlyphRunRenderState}
     * @param glyphCount   number of glyphs
     * @param color        packed ARGB shared by all glyphs
     */
    public void glyphRun(TextureSetup textureSetup, float[] glyphs, int glyphCount, int color) {
        submitGlyphRun(textureSetup, glyphs, glyphCount, color);
    }

    /**
     * Forgets the cached pose; called when the version's draw context changes.
     */
    protected final void clearSharedPose() {
        sharedPose = null;
    }

    /**
     * The live pose of the version's draw context, read every call to {@link #pose()}.
     *
     * @return the live pose; never retained
     */
    protected abstract Matrix3x2f livePose();

    /**
     * Submits a solid or vertical-gradient rectangle at the current pose and scissor.
     *
     * @param left        rounded left edge
     * @param top         rounded top edge
     * @param right       rounded right edge
     * @param bottom      rounded bottom edge
     * @param colorTop    packed ARGB at the top edge
     * @param colorBottom packed ARGB at the bottom edge
     */
    protected abstract void submitColoredRect(int left, int top, int right, int bottom, int colorTop, int colorBottom);

    /**
     * Submits a square-cornered frame at the current pose and scissor.
     *
     * @param left      rounded left edge
     * @param top       rounded top edge
     * @param right     rounded right edge
     * @param bottom    rounded bottom edge
     * @param thickness frame thickness, at least one
     * @param color     packed ARGB
     */
    protected abstract void submitFrame(int left, int top, int right, int bottom, int thickness, int color);

    /**
     * Submits a dotted outline at the current pose and scissor.
     *
     * @param width   outline width in whole local units
     * @param height  outline height in whole local units
     * @param dotSize dot side length in whole local units
     * @param step    distance between dot starts in whole local units
     * @param color   packed ARGB
     */
    protected abstract void submitDottedOutline(int width, int height, int dotSize, int step, int color);

    /**
     * Submits a solid or ring rounded rectangle at the current pose and scissor.
     *
     * @param left         snapped left edge
     * @param top          snapped top edge
     * @param right        snapped right edge
     * @param bottom       snapped bottom edge
     * @param colorTop     packed ARGB at the top
     * @param colorBottom  packed ARGB at the bottom
     * @param cornerRadius corner radius in local units
     * @param cornerMask   which corners are rounded
     * @param ringStroke   ring thickness in local units, or 0 for a solid fill
     */
    protected abstract void submitRoundedRect(float left, float top, float right, float bottom, int colorTop, int colorBottom, float cornerRadius, int cornerMask, float ringStroke);

    /**
     * Submits a rounded, textured rectangle at the current pose and scissor.
     *
     * @param textureSetup linearly filtered texture setup
     * @param left         snapped left edge
     * @param top          snapped top edge
     * @param right        snapped right edge
     * @param bottom       snapped bottom edge
     * @param cornerRadius corner radius in local units
     * @param tint         packed ARGB tint
     * @param textureU0    texture u at the left edge
     * @param textureV0    texture v at the top edge
     * @param textureU1    texture u at the right edge
     * @param textureV1    texture v at the bottom edge
     */
    protected abstract void submitRoundedTexturedRect(TextureSetup textureSetup, int left, int top, int right, int bottom, float cornerRadius, int tint, float textureU0, float textureV0, float textureU1, float textureV1);

    /**
     * Submits a textured rectangle at the current pose and scissor.
     *
     * @param textureSetup linearly filtered texture setup
     * @param left         rounded left edge
     * @param top          rounded top edge
     * @param right        rounded right edge
     * @param bottom       rounded bottom edge
     * @param tint         packed ARGB tint
     */
    protected abstract void submitBlit(TextureSetup textureSetup, int left, int top, int right, int bottom, int tint);

    /**
     * Submits a run of glyph quads at the current pose and scissor.
     *
     * @param textureSetup atlas texture setup
     * @param glyphs       packed glyph quads
     * @param glyphCount   number of glyphs
     * @param color        packed ARGB shared by all glyphs
     */
    protected abstract void submitGlyphRun(TextureSetup textureSetup, float[] glyphs, int glyphCount, int color);

    /**
     * Snaps a rounded shape to whole local units. Square shapes keep a fixed rounded side centred on the original
     * rectangle so circles do not change size as they animate across fractional positions.
     */
    private static Snapped snapShape(float positionX, float positionY, float width, float height) {
        int left = Math.round(positionX);
        int top = Math.round(positionY);
        int right = Math.round(positionX + width);
        int bottom = Math.round(positionY + height);
        if (Math.abs(width - height) < 1e-3f) {
            int side = Math.max(1, Math.round(width));
            left = Math.round(positionX + width * 0.5f - side * 0.5f);
            top = Math.round(positionY + height * 0.5f - side * 0.5f);
            right = left + side;
            bottom = top + side;
        }
        return new Snapped(left, top, Math.max(left + 1, right), Math.max(top + 1, bottom));
    }

    private record Snapped(int left, int top, int right, int bottom) {}

    private record Span(float start, float end) {
        /**
         * Places a one unit line on whole framebuffer pixels, so lines at every position are equally thick.
         */
        private static Span ofLine(int start, float pixelsPerUnit, float pixelOffset) {
            int startPixel = Math.round(start * pixelsPerUnit + pixelOffset);
            int thickness = Math.max(1, Math.round(pixelsPerUnit));
            return new Span((startPixel - pixelOffset) / pixelsPerUnit, (startPixel + thickness - pixelOffset) / pixelsPerUnit);
        }
    }
}
