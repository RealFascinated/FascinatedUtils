package cc.fascinated.fascinatedutils.mixin.guirenderstate.gui.renderer;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiGraphicsExtractor.class)
public interface GuiSpriteBlitInvoker {
    @Invoker("blitSprite")
    void alumite$blitSpriteRegion(RenderPipeline pipeline, TextureAtlasSprite sprite, int spriteWidth, int spriteHeight,
                                 int sourceX, int sourceY, int positionX, int positionY, int width, int height, int color);

    @Invoker("blitTiledSprite")
    void alumite$blitTiledSprite(RenderPipeline pipeline, TextureAtlasSprite sprite, int positionX, int positionY,
                                int width, int height, int sourceX, int sourceY, int tileWidth, int tileHeight,
                                int spriteWidth, int spriteHeight, int color);

    @Invoker("blitNineSlicedSprite")
    void alumite$blitNineSlicedSprite(RenderPipeline pipeline, TextureAtlasSprite sprite, GuiSpriteScaling.NineSlice scaling,
                                     int positionX, int positionY, int width, int height, int color);
}
