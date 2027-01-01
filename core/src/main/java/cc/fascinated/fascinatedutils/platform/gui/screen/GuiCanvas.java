package cc.fascinated.fascinatedutils.platform.gui.screen;

import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;

/**
 * Submits 2D draws in local coordinates under the current transform.
 */
public interface GuiCanvas {
    /**
     * Begins a new GUI draw stratum.
     */
    void beginStratum();

    /**
     * Pushes a translation and scale relative to the current transform.
     *
     * @param translateX the horizontal translation
     * @param translateY the vertical translation
     * @param scaleX the horizontal scale
     * @param scaleY the vertical scale
     */
    void pushTransform(float translateX, float translateY, float scaleX, float scaleY);

    /**
     * Pushes a scale starting from the identity transform.
     *
     * @param scaleX the horizontal scale
     * @param scaleY the vertical scale
     */
    void pushIdentityScale(float scaleX, float scaleY);

    /**
     * Restores the preceding transform.
     */
    void popTransform();

    /**
     * Pushes a scissor rectangle.
     *
     * @param left the left screen edge
     * @param top the top screen edge
     * @param right the right screen edge
     * @param bottom the bottom screen edge
     */
    void pushScissor(int left, int top, int right, int bottom);

    /**
     * Restores the preceding scissor.
     */
    void popScissor();

    /**
     * Fills a rectangle with a vertical gradient.
     *
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param width the width in local units
     * @param height the height in local units
     * @param colorTop the ARGB color at the top
     * @param colorBottom the ARGB color at the bottom
     */
    void fillRect(float positionX, float positionY, float width, float height, int colorTop, int colorBottom);

    /**
     * Draws a rectangular border.
     *
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param width the width in local units
     * @param height the height in local units
     * @param thickness the border thickness
     * @param color the ARGB border color
     */
    void border(float positionX, float positionY, float width, float height, float thickness, int color);

    /**
     * Draws a dotted outline at the local origin.
     *
     * @param width the width in local units
     * @param height the height in local units
     * @param dotSize the size of each dot
     * @param step the distance between consecutive dots
     * @param color the ARGB dot color
     */
    void dottedOutline(float width, float height, float dotSize, float step, int color);

    /**
     * Draws a rounded rectangle with a vertical gradient.
     *
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param width the width in local units
     * @param height the height in local units
     * @param radius the corner radius in local units
     * @param colorTop the ARGB color at the top
     * @param colorBottom the ARGB color at the bottom
     * @param cornerMask the bit mask of rounded corners
     * @param ringStroke the stroke width, or zero for a filled rectangle
     */
    void roundedRect(float positionX, float positionY, float width, float height, float radius, int colorTop, int colorBottom,
                     int cornerMask, float ringStroke);

    /**
     * Draws the blurred frame behind a rounded rectangle, so translucent panels show the world blurred behind them. The
     * caller draws its own translucent fill over the result.
     *
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param width the width in local units
     * @param height the height in local units
     * @param radius the corner radius in local units
     * @param tint the ARGB tint; its alpha fades the backdrop
     */
    void backdrop(float positionX, float positionY, float width, float height, float radius, int tint);

    /**
     * Draws a resolved texture.
     *
     * @param texture the resolved texture to draw
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param width the width in local units
     * @param height the height in local units
     * @param tint the ARGB tint
     */
    void texture(TextureRef texture, float positionX, float positionY, float width, float height, int tint);

    /**
     * Draws a texture region with rounded corners.
     *
     * @param texture the resolved texture to draw
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param width the width in local units
     * @param height the height in local units
     * @param radius the corner radius in local units
     * @param tint the ARGB tint
     * @param minU the left texture coordinate
     * @param minV the top texture coordinate
     * @param maxU the right texture coordinate
     * @param maxV the bottom texture coordinate
     */
    void roundedTexture(TextureRef texture, float positionX, float positionY, float width, float height, float radius, int tint,
                        float minU, float minV, float maxU, float maxV);

    /**
     * Draws a resolved GUI atlas sprite.
     *
     * @param sprite the resolved sprite to draw
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param width the width in local units
     * @param height the height in local units
     * @param tint the ARGB tint
     */
    void sprite(SpriteRef sprite, float positionX, float positionY, float width, float height, int tint);

    /**
     * Draws a region of a resolved GUI atlas sprite.
     *
     * @param sprite the resolved sprite to draw
     * @param textureWidth the full source width
     * @param textureHeight the full source height
     * @param sourceX the horizontal offset in the source
     * @param sourceY the vertical offset in the source
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param width the width in local units
     * @param height the height in local units
     */
    void spriteRegion(SpriteRef sprite, int textureWidth, int textureHeight, int sourceX, int sourceY,
                      float positionX, float positionY, float width, float height);

    /**
     * Draws a laid-out line.
     *
     * @param line the resolved text line to draw
     * @param positionX the left edge in local units
     * @param lineTop the top of the line in local units
     * @param color the ARGB text color
     * @param shadow whether to draw a shadow
     */
    void text(TextLine line, float positionX, float lineTop, int color, boolean shadow);

    /**
     * Draws literal text, using the GUI glyph atlas when requested and the atlas covers the text.
     *
     * @param text the literal text to draw
     * @param positionX the left edge in local units
     * @param lineTop the top of the line in local units
     * @param color the ARGB text color
     * @param shadow whether to draw a shadow
     * @param bold whether to draw bold glyphs
     * @param guiFont whether to prefer the GUI glyph atlas
     */
    void text(String text, float positionX, float lineTop, int color, boolean shadow, boolean bold, boolean guiFont);

    /**
     * Measures an icon including space for its decorations.
     *
     * @param icon the item icon to measure
     * @param iconSize the width of the undecorated icon
     * @return the required width in local units
     */
    int itemWidth(ItemIcon icon, int iconSize);

    /**
     * Draws an item with its decorations.
     *
     * @param icon the item icon to draw
     * @param positionX the left edge in local units
     * @param positionY the top edge in local units
     * @param alpha the item opacity
     */
    void item(ItemIcon icon, int positionX, int positionY, float alpha);
}
