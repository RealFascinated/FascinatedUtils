package cc.fascinated.fascinatedutils.mixin.guirenderstate.gui.renderer;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Calls the private sprite blits of {@link GuiGraphics} so the renderer can draw with its own pipelines.
 */
@Mixin(GuiGraphics.class)
public interface GuiSpriteBlitInvoker {
    /**
     * Blits a region of a sprite with the given pipeline.
     *
     * @param pipeline     the pipeline to draw with
     * @param sprite       the sprite to sample
     * @param spriteWidth  the sprite's full width in texels
     * @param spriteHeight the sprite's full height in texels
     * @param sourceX      the region's x in the sprite
     * @param sourceY      the region's y in the sprite
     * @param positionX    the destination x in local units
     * @param positionY    the destination y in local units
     * @param width        the destination width in local units
     * @param height       the destination height in local units
     * @param color        the packed ARGB tint
     */
    @Invoker("blitSprite")
    void alumite$blitSpriteRegion(RenderPipeline pipeline, TextureAtlasSprite sprite, int spriteWidth, int spriteHeight,
                                  int sourceX, int sourceY, int positionX, int positionY, int width, int height, int color);

    /**
     * Blits a sprite tiled across a destination rectangle.
     *
     * @param pipeline     the pipeline to draw with
     * @param sprite       the sprite to tile
     * @param positionX    the destination x in local units
     * @param positionY    the destination y in local units
     * @param width        the destination width in local units
     * @param height       the destination height in local units
     * @param sourceX      the tile's x in the sprite
     * @param sourceY      the tile's y in the sprite
     * @param tileWidth    the tile width in local units
     * @param tileHeight   the tile height in local units
     * @param spriteWidth  the sprite's full width in texels
     * @param spriteHeight the sprite's full height in texels
     * @param color        the packed ARGB tint
     */
    @Invoker("blitTiledSprite")
    void alumite$blitTiledSprite(RenderPipeline pipeline, TextureAtlasSprite sprite, int positionX, int positionY,
                                 int width, int height, int sourceX, int sourceY, int tileWidth, int tileHeight,
                                 int spriteWidth, int spriteHeight, int color);

    /**
     * Blits a nine-sliced sprite into a destination rectangle.
     *
     * @param pipeline the pipeline to draw with
     * @param sprite   the sprite to slice
     * @param scaling  the nine-slice borders of the sprite
     * @param positionX the destination x in local units
     * @param positionY the destination y in local units
     * @param width    the destination width in local units
     * @param height   the destination height in local units
     * @param color    the packed ARGB tint
     */
    @Invoker("blitNineSlicedSprite")
    void alumite$blitNineSlicedSprite(RenderPipeline pipeline, TextureAtlasSprite sprite, GuiSpriteScaling.NineSlice scaling,
                                      int positionX, int positionY, int width, int height, int color);
}
