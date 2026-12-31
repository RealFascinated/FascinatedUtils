package cc.fascinated.fascinatedutils.renderer;

import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.renderer.text.render.VanillaTextRenderer;
import cc.fascinated.fascinatedutils.renderer.texture.LinearTextureSetup;
import cc.fascinated.fascinatedutils.mixin.guirenderstate.gui.renderer.GuiSpriteBlitInvoker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * Renderer2D for the 26.3 draw context. Shared drawing logic lives in {@link AbstractRenderer2D}; this class maps its
 * hooks onto {@link GuiGraphicsExtractor}, the vanilla text renderer and the sprite blit invoker.
 */
public class Renderer2D extends AbstractRenderer2D {
    private final VanillaTextRenderer textRenderer;
    private final MeshRenderer meshRenderer;
    private GuiGraphicsExtractor graphics;

    /**
     * Creates a renderer.
     *
     * @param textService the shared text layout service
     */
    public Renderer2D(MinecraftTextService textService) {
        this(textService, new MeshRenderer());
    }

    private Renderer2D(MinecraftTextService textService, MeshRenderer meshRenderer) {
        super(textService, meshRenderer);
        this.meshRenderer = meshRenderer;
        this.textRenderer = textService.getTextRenderer();
    }

    /**
     * Points this canvas at another draw context so one instance can be reused across frames.
     *
     * @param graphics the new draw context
     */
    public void rebind(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
        this.meshRenderer.rebind(graphics);
    }

    @Override
    protected void nextStratum() {
        graphics.nextStratum();
    }

    @Override
    protected void pushPose() {
        graphics.pose().pushMatrix();
    }

    @Override
    protected void popPose() {
        graphics.pose().popMatrix();
    }

    @Override
    protected void translatePose(float translateX, float translateY) {
        graphics.pose().translate(translateX, translateY);
    }

    @Override
    protected void scalePose(float scaleX, float scaleY) {
        graphics.pose().scale(scaleX, scaleY);
    }

    @Override
    protected void resetPose() {
        graphics.pose().identity();
    }

    @Override
    protected void enableScissor(int left, int top, int right, int bottom) {
        graphics.enableScissor(left, top, right, bottom);
    }

    @Override
    protected void disableScissor() {
        graphics.disableScissor();
    }

    @Override
    protected void drawTextLine(MinecraftTextLine text, float positionX, float positionY, int color, boolean shadow) {
        textRenderer.draw(graphics, text, positionX, positionY, color, shadow);
    }

    @Override
    protected void drawComponent(Component text, float positionX, float positionY, int color, boolean shadow) {
        textRenderer.draw(graphics, text, positionX, positionY, color, shadow);
    }

    @Override
    protected void drawSequence(FormattedCharSequence text, float positionX, float positionY, int color, boolean shadow) {
        textRenderer.draw(graphics, text, positionX, positionY, color, shadow);
    }

    @Override
    protected void drawFakeItem(ItemStack stack, int originX, int originY) {
        graphics.fakeItem(stack, originX, originY);
    }

    @Override
    protected void drawItem(LocalPlayer player, ItemStack stack, int originX, int originY, int seed) {
        graphics.item(player, stack, originX, originY, seed);
    }

    @Override
    protected TextureSetup linearTextureSetup(TextureRef texture) {
        return LinearTextureSetup.of(((MinecraftAsset) texture).texture());
    }

    @Override
    protected void blitSpriteRegion(TextureAtlasSprite sprite, int textureWidth, int textureHeight, int sourceX, int sourceY, int drawWidth, int drawHeight, int color) {
        ((GuiSpriteBlitInvoker) graphics).alumite$blitSpriteRegion(RenderPipelines.GUI_TEXTURED, sprite, textureWidth, textureHeight,
                sourceX, sourceY, 0, 0, drawWidth, drawHeight, color);
    }

    @Override
    protected void blitStretchedSprite(TextureAtlasSprite sprite, int positionX, int positionY, int width, int height, int color) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, positionX, positionY, width, height, color);
    }

    @Override
    protected void blitTiledSprite(TextureAtlasSprite sprite, int positionX, int positionY, int width, int height, int tileWidth, int tileHeight, int color) {
        ((GuiSpriteBlitInvoker) graphics).alumite$blitTiledSprite(RenderPipelines.GUI_TEXTURED, sprite, positionX, positionY,
                width, height, 0, 0, tileWidth, tileHeight, tileWidth, tileHeight, color);
    }

    @Override
    protected void blitNineSlicedSprite(TextureAtlasSprite sprite, GuiSpriteScaling.NineSlice nineSlice, int positionX, int positionY, int width, int height, int color) {
        ((GuiSpriteBlitInvoker) graphics).alumite$blitNineSlicedSprite(RenderPipelines.GUI_TEXTURED, sprite, nineSlice,
                positionX, positionY, width, height, color);
    }
}
