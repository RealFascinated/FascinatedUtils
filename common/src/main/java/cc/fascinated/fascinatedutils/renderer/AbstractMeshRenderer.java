package cc.fascinated.fascinatedutils.renderer;

import cc.fascinated.fascinatedutils.gui.render.RectCornerRoundMask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2f;

/**
 * Snaps GUI geometry to whole framebuffer pixels and hands each element to a version-specific submit hook. Every element is
 * submitted straight into the active GUI render state with the pose and scissor captured at call time, so paint order is
 * call order and vanilla sorts and merges elements that share a pipeline, scissor and texture setup.
 *
 * <p>Edges are rounded to whole local units and then to whole pixels, so abutting rectangles never overlap or leave a
 * gap, and borders stay sharp on every side when a unit is not a whole number of pixels. Each version's
 * {@code MeshRenderer} extends this class and implements the hooks with its own vanilla element types.
 */
public abstract class AbstractMeshRenderer {
    private Matrix3x2f sharedPose;
    private Matrix3x2f pixelPose = new Matrix3x2f();
    private int pixelPoseGuiScale = 1;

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
     * Fills a rectangle with a vertical gradient.
     *
     * @param positionX   local left
     * @param positionY   local top
     * @param width       local width
     * @param height      local height
     * @param colorTop    packed ARGB at the top edge
     * @param colorBottom packed ARGB at the bottom edge
     */
    public void fillRect(float positionX, float positionY, float width, float height, int colorTop, int colorBottom) {
        Placed placed = place(snapEdges(positionX, positionY, width, height));
        submitColoredRect(placed.pose(), placed.left(), placed.top(), placed.right(), placed.bottom(), colorTop, colorBottom);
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
        Placed placed = place(snapEdges(positionX, positionY, width, height));
        submitFrame(placed.pose(), placed.left(), placed.top(), placed.right(), placed.bottom(), placed.thickness(Math.max(1, Math.round(thickness))), color);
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
        Placed placed = place(snapShape(positionX, positionY, width, height));
        submitRoundedRect(placed.pose(), placed.left(), placed.top(), placed.right(), placed.bottom(), colorTop, colorBottom,
                cornerRadius * placed.pixelsPerUnit(), cornerMask, ringStroke > 0f ? placed.thickness(ringStroke) : 0);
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
        Placed placed = place(snapEdges(positionX, positionY, width, height));
        submitRoundedTexturedRect(textureSetup, placed.pose(), placed.left(), placed.top(), placed.right(), placed.bottom(), 0f, tint, 0f, 0f, 1f, 1f);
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
        Placed placed = place(snapShape(positionX, positionY, width, height));
        submitRoundedTexturedRect(textureSetup, placed.pose(), placed.left(), placed.top(), placed.right(), placed.bottom(),
                cornerRadius * placed.pixelsPerUnit(), tint, textureU0, textureV0, textureU1, textureV1);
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
     * Submits a solid or vertical-gradient rectangle at the given pose and the current scissor.
     *
     * @param pose        transform of the given edges; never mutate it
     * @param left        rounded left edge
     * @param top         rounded top edge
     * @param right       rounded right edge
     * @param bottom      rounded bottom edge
     * @param colorTop    packed ARGB at the top edge
     * @param colorBottom packed ARGB at the bottom edge
     */
    protected abstract void submitColoredRect(Matrix3x2f pose, int left, int top, int right, int bottom, int colorTop, int colorBottom);

    /**
     * Submits a square-cornered frame at the given pose and the current scissor.
     *
     * @param pose      transform of the given edges; never mutate it
     * @param left      rounded left edge
     * @param top       rounded top edge
     * @param right     rounded right edge
     * @param bottom    rounded bottom edge
     * @param thickness frame thickness, at least one
     * @param color     packed ARGB
     */
    protected abstract void submitFrame(Matrix3x2f pose, int left, int top, int right, int bottom, int thickness, int color);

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
     * Submits a solid or ring rounded rectangle at the given pose and the current scissor.
     *
     * @param pose         transform of the given edges; never mutate it
     * @param left         snapped left edge
     * @param top          snapped top edge
     * @param right        snapped right edge
     * @param bottom       snapped bottom edge
     * @param colorTop     packed ARGB at the top
     * @param colorBottom  packed ARGB at the bottom
     * @param cornerRadius corner radius in units of the edges
     * @param cornerMask   which corners are rounded
     * @param ringStroke   ring thickness in units of the edges, or 0 for a solid fill
     */
    protected abstract void submitRoundedRect(Matrix3x2f pose, int left, int top, int right, int bottom, int colorTop, int colorBottom, float cornerRadius, int cornerMask, int ringStroke);

    /**
     * Submits a rounded, textured rectangle at the given pose and the current scissor.
     *
     * @param textureSetup linearly filtered texture setup
     * @param pose         transform of the given edges; never mutate it
     * @param left         snapped left edge
     * @param top          snapped top edge
     * @param right        snapped right edge
     * @param bottom       snapped bottom edge
     * @param cornerRadius corner radius in units of the edges
     * @param tint         packed ARGB tint
     * @param textureU0    texture u at the left edge
     * @param textureV0    texture v at the top edge
     * @param textureU1    texture u at the right edge
     * @param textureV1    texture v at the bottom edge
     */
    protected abstract void submitRoundedTexturedRect(TextureSetup textureSetup, Matrix3x2f pose, int left, int top, int right, int bottom, float cornerRadius, int tint, float textureU0, float textureV0, float textureU1, float textureV1);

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

    private static Snapped snapEdges(float positionX, float positionY, float width, float height) {
        int left = Math.round(positionX);
        int top = Math.round(positionY);
        return new Snapped(left, top, Math.max(left + 1, Math.round(positionX + width)), Math.max(top + 1, Math.round(positionY + height)));
    }

    /**
     * Moves snapped edges onto the framebuffer's pixels. One unit lines and squares get the same pixel size wherever they
     * land, so separators stay equally thick and circles stay round. A rotated or mirrored pose has no pixel grid to snap
     * to, so its edges stay in local units.
     */
    private Placed place(Snapped edges) {
        Matrix3x2f pose = pose();
        int width = edges.right() - edges.left();
        int height = edges.bottom() - edges.top();
        if (pose.m01() != 0f || pose.m10() != 0f || pose.m00() <= 0f || pose.m11() <= 0f) {
            return new Placed(pose, edges.left(), edges.top(), edges.right(), edges.bottom(), 1f);
        }
        int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        if (guiScale != pixelPoseGuiScale) {
            pixelPose = new Matrix3x2f().scale(1f / guiScale);
            pixelPoseGuiScale = guiScale;
        }
        float scaleX = pose.m00() * guiScale;
        float scaleY = pose.m11() * guiScale;
        float offsetX = pose.m20() * guiScale;
        float offsetY = pose.m21() * guiScale;
        int left = Math.round(edges.left() * scaleX + offsetX);
        int top = Math.round(edges.top() * scaleY + offsetY);
        boolean square = width == height;
        int right = square || width == 1 ? left + Math.round(width * scaleX) : Math.round(edges.right() * scaleX + offsetX);
        int bottom = square || height == 1 ? top + Math.round(height * scaleY) : Math.round(edges.bottom() * scaleY + offsetY);
        return new Placed(pixelPose, left, top, Math.max(left + 1, right), Math.max(top + 1, bottom), Math.min(scaleX, scaleY));
    }

    private record Snapped(int left, int top, int right, int bottom) {}

    private record Placed(Matrix3x2f pose, int left, int top, int right, int bottom, float pixelsPerUnit) {
        private int thickness(float units) {
            return Math.max(1, Math.round(units * pixelsPerUnit));
        }
    }
}
