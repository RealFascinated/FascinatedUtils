package cc.fascinated.fascinatedutils.renderer;

import cc.fascinated.fascinatedutils.platform.gui.screen.GuiCanvas;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.renderer.text.atlas.GlyphAtlas;
import cc.fascinated.fascinatedutils.renderer.texture.LinearTextureSetup;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.renderer.text.atlas.TextVariant;
import cc.fascinated.fascinatedutils.renderer.text.render.VanillaTextRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import cc.fascinated.fascinatedutils.mixin.guirenderstate.gui.renderer.GuiSpriteBlitInvoker;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;
import net.minecraft.world.item.ItemStack;

/**
 * GUI draw primitives. Every call is submitted immediately with the pose and scissor of the draw context at call time,
 * so paint order is call order. Geometry goes through {@link MeshRenderer}; text, sprites and items go through the
 * draw context. Frame state (pose stack, clips, alpha stack) lives in {@code AlumiteGuiRenderer}.
 *
 * <p>Sizes and positions are in local units, that is, whatever the current pose maps to the screen. Rectangle edges are
 * rounded to whole local units.
 */
public class Renderer2D implements GuiCanvas {
    private final MinecraftTextService textService;
    private final VanillaTextRenderer textRenderer;
    private static final int OPAQUE_WHITE = 0xFFFFFFFF;
    private static final int ITEM_BAR_BACKGROUND = 0xFF000000;
    private static final int ITEM_COOLDOWN_OVERLAY = 0x7FFFFFFF;
    /**
     * Alpha multiplier captured by {@code GuiItemRenderState} instances created right now. Only non-default between
     * the set and reset around an item submission in this class.
     */
    private static float guiItemAlpha = 1f;
    private GuiGraphicsExtractor graphics;
    private final MeshRenderer mesh;

    /**
     * Creates a renderer.
     *
     * @param textService the shared text layout service
     */
    public Renderer2D(MinecraftTextService textService) {
        this.mesh = new MeshRenderer();
        this.textService = textService;
        this.textRenderer = textService.getTextRenderer();
    }

    /**
     * Alpha multiplier to capture on GUI items submitted right now; read by the item render state mixin.
     *
     * @return the alpha in the range 0 to 1
     */
    public static float guiItemAlpha() {
        return guiItemAlpha;
    }

    private static int scaleColorAlpha(int color, float factor) {
        if (factor >= 0.999f) {
            return color;
        }
        int scaledAlpha = Math.clamp(Math.round(ARGB.alpha(color) * factor), 0, 255);
        return ARGB.color(scaledAlpha, ARGB.red(color), ARGB.green(color), ARGB.blue(color));
    }

    /**
     * Vanilla treats text alpha below four as fully opaque, so text that faded that far must be skipped instead.
     */
    private static boolean isTextInvisible(int argb) {
        return (argb & 0xFC000000) == 0;
    }

    /**
     * Points this canvas at another draw context so one instance can be reused across frames.
     *
     * @param graphics the new draw context
     */
    public void rebind(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
        this.mesh.rebind(graphics);
    }

    @Override
    public void beginStratum() {
        graphics.nextStratum();
    }

    @Override
    public void pushTransform(float translateX, float translateY, float scaleX, float scaleY) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(translateX, translateY);
        graphics.pose().scale(scaleX, scaleY);
    }

    @Override
    public void pushIdentityScale(float scaleX, float scaleY) {
        graphics.pose().pushMatrix();
        graphics.pose().identity();
        graphics.pose().scale(scaleX, scaleY);
    }

    @Override
    public void popTransform() {
        graphics.pose().popMatrix();
    }

    @Override
    public void pushScissor(int left, int top, int right, int bottom) {
        graphics.enableScissor(left, top, right, bottom);
    }

    @Override
    public void popScissor() {
        graphics.disableScissor();
    }

    /**
     * Draws a dotted rectangle outline from the local origin.
     *
     * @param width   outline width
     * @param height  outline height
     * @param dotSize dot side length
     * @param step    distance between dot starts
     * @param color   packed ARGB
     */
    @Override
    public void dottedOutline(float width, float height, float dotSize, float step, int color) {
        if (ARGB.alpha(color) == 0) {
            return;
        }
        mesh.dottedOutline(width, height, dotSize, step, color);
    }

    /**
     * Fills a rectangle with a vertical gradient.
     *
     * @param positionX   local left
     * @param positionY   local top
     * @param width       local width
     * @param height      local height
     * @param colorTop    packed ARGB at the top
     * @param colorBottom packed ARGB at the bottom
     */
    @Override
    public void fillRect(float positionX, float positionY, float width, float height, int colorTop, int colorBottom) {
        if (width < 1e-3f || height < 1e-3f || (ARGB.alpha(colorTop) == 0 && ARGB.alpha(colorBottom) == 0)) {
            return;
        }
        mesh.fillRect(positionX, positionY, width, height, colorTop, colorBottom);
    }

    /**
     * Draws a square-cornered border inside the rectangle.
     *
     * @param positionX local left
     * @param positionY local top
     * @param width     local width
     * @param height    local height
     * @param thickness requested thickness; rounded, at least one
     * @param color     packed ARGB
     */
    @Override
    public void border(float positionX, float positionY, float width, float height, float thickness, int color) {
        if (width < 1e-3f || height < 1e-3f || ARGB.alpha(color) == 0) {
            return;
        }
        mesh.border(positionX, positionY, width, height, thickness, color);
    }

    @Override
    public void roundedRect(float positionX, float positionY, float width, float height, float cornerRadius,
                            int colorTop, int colorBottom, int cornerMask, float ringStroke) {
        if (width < 1e-3f || height < 1e-3f || (ARGB.alpha(colorTop) == 0 && ARGB.alpha(colorBottom) == 0)) {
            return;
        }
        mesh.roundedRect(positionX, positionY, width, height, cornerRadius, colorTop, colorBottom, cornerMask, ringStroke);
    }

    /**
     * Draws a resolved rich text line.
     *
     * @param text      rich text
     * @param positionX left origin
     * @param positionY layout line top
     * @param color     packed ARGB text color
     * @param shadow    whether to draw vanilla text shadow
     */
    @Override
    public void text(TextLine text, float positionX, float positionY, int color, boolean shadow) {
        if (isTextInvisible(color)) {
            return;
        }
        textRenderer.draw(graphics, (MinecraftTextLine) text, positionX, positionY, color, shadow);
    }

    private void drawItemCount(Component text, float positionX, float positionY, int color, boolean shadow) {
        if (isTextInvisible(color)) {
            return;
        }
        textRenderer.draw(graphics, text, positionX, positionY, color, shadow);
    }

    /**
     * Draws a literal string. With the GUI font, strings the glyph atlas covers are drawn
     * from it (without shadow); everything else uses the vanilla font.
     *
     * @param text      string content
     * @param positionX left origin
     * @param positionY layout line top
     * @param color     packed ARGB text color
     * @param shadow    whether vanilla shadow is drawn
     * @param bold      whether bold styling is applied
     * @param guiFont   whether to prefer the mod's GUI font
     */
    @Override
    public void text(String text, float positionX, float positionY, int color, boolean shadow, boolean bold, boolean guiFont) {
        if (isTextInvisible(color)) {
            return;
        }
        if (guiFont) {
            GlyphAtlas atlas = GlyphAtlas.get(bold);
            if (atlas.canRender(text)) {
                atlas.draw(mesh, text, positionX, positionY, color);
                return;
            }
        }
        textRenderer.draw(graphics, textService.literalSequence(TextVariant.of(guiFont, bold), text), positionX, positionY, color, shadow);
    }

    @Override
    public int itemWidth(ItemIcon icon, int iconSize) {
        ItemStack stack = (ItemStack) (Object) icon;
        return iconSize + (icon.isEmptyIcon() || stack.getCount() == 1 ? 0 : 1 + itemCountLeftOverflow(stack));
    }

    @Override
    public void item(ItemIcon icon, int positionX, int positionY, float alpha) {
        ItemStack stack = (ItemStack) (Object) icon;
        if (icon.isEmptyIcon() || alpha <= 0f) {
            return;
        }
        int originX = positionX + (stack.getCount() == 1 ? 0 : itemCountLeftOverflow(stack));
        LocalPlayer player = Minecraft.getInstance().player;
        guiItemAlpha = alpha;
        try {
            if (player == null) {
                graphics.fakeItem(stack, originX, positionY);
            } else {
                int seed = Math.floorMod(player.tickCount * 31 + stack.hashCode(), Integer.MAX_VALUE);
                graphics.item(player, stack, originX, positionY, seed);
            }
        } finally {
            guiItemAlpha = 1f;
        }
        drawItemDecorations(stack, originX, positionY, alpha);
    }

    private int itemCountLeftOverflow(ItemStack stack) {
        return Math.max(0, Math.round(Minecraft.getInstance().font.width(String.valueOf(stack.getCount())) - 17f));
    }

    /**
     * Draws a texture over a rectangle, sampled linearly.
     *
     * @param texture   id of a texture registered with the texture manager
     * @param positionX local left
     * @param positionY local top
     * @param width     local width
     * @param height    local height
     * @param tint  packed ARGB tint
     */
    @Override
    public void texture(TextureRef texture, float positionX, float positionY, float width, float height, int tint) {
        if (width < 1e-3f || height < 1e-3f || ARGB.alpha(tint) == 0) {
            return;
        }
        mesh.texturedRect(LinearTextureSetup.of(((MinecraftAsset) texture).texture()), positionX, positionY, width, height, tint);
    }

    /**
     * Draws a sub-rectangle of a texture over a rounded rectangle, so the rounded mask applies to the destination
     * rectangle while a cropped region is sampled; pass {@code 0, 0, 1, 1} for the whole texture. The texture is sampled
     * linearly.
     *
     * @param texture      texture or sprite id
     * @param positionX    local left
     * @param positionY    local top
     * @param width        local width
     * @param height       local height
     * @param cornerRadius corner radius
     * @param tint     packed ARGB tint
     * @param textureU0    texture u at the left edge, 0 to 1 across the full texture
     * @param textureV0    texture v at the top edge
     * @param textureU1    texture u at the right edge
     * @param textureV1    texture v at the bottom edge
     */
    @Override
    public void roundedTexture(TextureRef texture, float positionX, float positionY, float width, float height, float cornerRadius, int tint, float textureU0, float textureV0, float textureU1, float textureV1) {
        if (width < 1e-3f || height < 1e-3f || ARGB.alpha(tint) == 0) {
            return;
        }
        mesh.roundedTexturedRect(LinearTextureSetup.of(((MinecraftAsset) texture).texture()), positionX, positionY, width, height, cornerRadius, tint, textureU0, textureV0, textureU1, textureV1);
    }

    /**
     * Draws a GUI atlas sprite stretched over a rectangle.
     *
     * @param spriteRef sprite id
     * @param positionX local left
     * @param positionY local top
     * @param width     local width
     * @param height    local height
     * @param tint  packed ARGB tint
     */
    @Override
    public void sprite(SpriteRef spriteRef, float positionX, float positionY, float width, float height, int tint) {
        if (width < 1e-3f || height < 1e-3f || ARGB.alpha(tint) == 0) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(positionX, positionY);
        blitSprite((MinecraftAsset) spriteRef, 0, 0, Math.max(1, Math.round(width)), Math.max(1, Math.round(height)), tint);
        graphics.pose().popMatrix();
    }

    /**
     * Draws part of a GUI atlas sprite stretched over a rectangle.
     *
     * @param spriteRef     sprite id
     * @param textureWidth  width of the full sprite texture
     * @param textureHeight height of the full sprite texture
     * @param sourceX       left of the source region
     * @param sourceY       top of the source region
     * @param positionX     local left
     * @param positionY     local top
     * @param width         local width
     * @param height        local height
     */
    @Override
    public void spriteRegion(SpriteRef spriteRef, int textureWidth, int textureHeight, int sourceX, int sourceY, float positionX, float positionY, float width, float height) {
        if (width < 1e-3f || height < 1e-3f) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(positionX, positionY);
        int drawWidth = Math.max(1, Math.round(width));
        int drawHeight = Math.max(1, Math.round(height));
        MinecraftAsset asset = (MinecraftAsset) spriteRef;
        TextureAtlasSprite sprite = asset.sprite();
        if (asset.scaling() instanceof GuiSpriteScaling.Stretch) {
            ((GuiSpriteBlitInvoker) graphics).alumite$blitSpriteRegion(RenderPipelines.GUI_TEXTURED, sprite, textureWidth, textureHeight,
                    sourceX, sourceY, 0, 0, drawWidth, drawHeight, OPAQUE_WHITE);
        } else {
            graphics.enableScissor(0, 0, drawWidth, drawHeight);
            blitSprite(asset, -sourceX, -sourceY, textureWidth, textureHeight, OPAQUE_WHITE);
            graphics.disableScissor();
        }
        graphics.pose().popMatrix();
    }

    private void drawItemDecorations(ItemStack stack, int originX, int originY, float alpha) {
        if (stack.isBarVisible()) {
            int left = originX + 2;
            int top = originY + 13;
            fillItemRect(left, top, 13, 2, ITEM_BAR_BACKGROUND, alpha);
            fillItemRect(left, top, stack.getBarWidth(), 1, ARGB.opaque(stack.getBarColor()), alpha);
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        float cooldown = player == null ? 0f : player.getCooldowns().getCooldownPercent(stack, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        if (cooldown > 0f) {
            int top = originY + Mth.floor(16f * (1f - cooldown));
            fillItemRect(originX, top, 16, Mth.ceil(16f * cooldown), ITEM_COOLDOWN_OVERLAY, alpha);
        }
        if (stack.getCount() != 1) {
            String amount = String.valueOf(stack.getCount());
            drawItemCount(Component.literal(amount), originX + 19 - 2 - minecraft.font.width(amount), originY + 6 + 2,
                    scaleColorAlpha(OPAQUE_WHITE, alpha), true);
        }
    }

    private void blitSprite(MinecraftAsset asset, int positionX, int positionY, int width, int height, int color) {
        TextureAtlasSprite sprite = asset.sprite();
        GuiSpriteBlitInvoker invoker = (GuiSpriteBlitInvoker) graphics;
        switch (asset.scaling()) {
            case GuiSpriteScaling.Stretch stretch -> graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, positionX, positionY, width, height, color);
            case GuiSpriteScaling.Tile tile -> invoker.alumite$blitTiledSprite(RenderPipelines.GUI_TEXTURED, sprite, positionX, positionY,
                    width, height, 0, 0, tile.width(), tile.height(), tile.width(), tile.height(), color);
            case GuiSpriteScaling.NineSlice nineSlice -> invoker.alumite$blitNineSlicedSprite(RenderPipelines.GUI_TEXTURED, sprite, nineSlice,
                    positionX, positionY, width, height, color);
            default -> { }
        }
    }

    private void fillItemRect(int left, int top, int width, int height, int color, float alpha) {
        int tint = scaleColorAlpha(color, alpha);
        fillRect(left, top, width, height, tint, tint);
    }
}
