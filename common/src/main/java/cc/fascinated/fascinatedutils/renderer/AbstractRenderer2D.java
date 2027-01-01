package cc.fascinated.fascinatedutils.renderer;

import cc.fascinated.fascinatedutils.platform.gui.screen.GuiCanvas;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.renderer.text.atlas.AbstractGlyphAtlas;
import cc.fascinated.fascinatedutils.renderer.backdrop.BackdropBlur;
import cc.fascinated.fascinatedutils.renderer.text.atlas.GlyphAtlas;
import cc.fascinated.fascinatedutils.renderer.text.atlas.TextVariant;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;
import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * Version-independent GUI draw primitives. Geometry goes through an {@link AbstractMeshRenderer}; text, sprites, items
 * and the draw context's pose and scissor go through protected hooks that each version implements. Every call is
 * submitted immediately, so paint order is call order.
 *
 * <p>Sizes and positions are in local units, that is, whatever the current pose maps to the screen. Rectangle edges are
 * rounded to whole local units.
 */
public abstract class AbstractRenderer2D implements GuiCanvas {
    /**
     * Keeps float error on an edge that sits exactly on a pixel from growing the clip by one.
     */
    private static final float SCISSOR_EPSILON = 1e-3f;
    private static final int OPAQUE_WHITE = 0xFFFFFFFF;
    private static final int ITEM_BAR_BACKGROUND = 0xFF000000;
    private static final int ITEM_COOLDOWN_OVERLAY = 0x7FFFFFFF;
    /**
     * Distance from the vanilla layout line top down to its baseline, in local units before any scale.
     */
    private static final float VANILLA_BASELINE_OFFSET = 8f;
    /**
     * Alpha multiplier captured by {@code GuiItemRenderState} instances created right now. Only non-default between
     * the set and reset around an item submission in this class.
     */
    private static float guiItemAlpha = 1f;
    private final MinecraftTextService textService;
    private final AbstractMeshRenderer mesh;

    /**
     * Creates the shared renderer logic.
     *
     * @param textService the shared text layout service
     * @param mesh        the version's geometry renderer, used for every rectangle, border and glyph run
     */
    protected AbstractRenderer2D(MinecraftTextService textService, AbstractMeshRenderer mesh) {
        this.textService = textService;
        this.mesh = mesh;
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

    @Override
    public void beginStratum() {
        nextStratum();
    }

    @Override
    public void pushTransform(float translateX, float translateY, float scaleX, float scaleY) {
        pushPose();
        translatePose(translateX, translateY);
        scalePose(scaleX, scaleY);
    }

    @Override
    public void pushIdentityScale(float scaleX, float scaleY) {
        pushPose();
        resetPose();
        scalePose(scaleX, scaleY);
    }

    @Override
    public void popTransform() {
        popPose();
    }

    @Override
    public void pushScissor(int left, int top, int right, int bottom) {
        // Vanilla clips in whole GUI pixels and rounds both the position and the size down, which cuts off the right and
        // bottom edges under a fractional pose. Rounding outward instead keeps everything inside the clip visible.
        Matrix3x2f pose = mesh.pose();
        Vector2f topLeft = pose.transformPosition(left, top, new Vector2f());
        Vector2f bottomRight = pose.transformPosition(right, bottom, new Vector2f());
        pushPose();
        resetPose();
        enableScissor(Mth.floor(topLeft.x + SCISSOR_EPSILON), Mth.floor(topLeft.y + SCISSOR_EPSILON),
                Mth.ceil(bottomRight.x - SCISSOR_EPSILON), Mth.ceil(bottomRight.y - SCISSOR_EPSILON));
        popPose();
    }

    @Override
    public void popScissor() {
        disableScissor();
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
        drawTextLine((MinecraftTextLine) text, positionX, positionY, color, shadow);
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
        if (!guiFont) {
            drawSequence(textService.literalSequence(TextVariant.of(false, bold), text), positionX, positionY, color, shadow);
            return;
        }
        GlyphAtlas atlas = GlyphAtlas.get(bold);
        if (atlas.canRender(text)) {
            atlas.draw(mesh, text, positionX, positionY, color);
            return;
        }
        // The vanilla sequence is drawn at the atlas size, moving it so its baseline lands on the atlas baseline.
        float translateY = Math.round(positionY) + AbstractGlyphAtlas.BASELINE_OFFSET - VANILLA_BASELINE_OFFSET * AbstractGlyphAtlas.VANILLA_FALLBACK_SCALE;
        pushTransform(Math.round(positionX), translateY, AbstractGlyphAtlas.VANILLA_FALLBACK_SCALE, AbstractGlyphAtlas.VANILLA_FALLBACK_SCALE);
        drawSequence(textService.literalSequence(TextVariant.of(true, bold), text), 0, 0, color, shadow);
        popTransform();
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
                drawFakeItem(stack, originX, positionY);
            } else {
                int seed = Math.floorMod(player.tickCount * 31 + stack.hashCode(), Integer.MAX_VALUE);
                drawItem(player, stack, originX, positionY, seed);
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
        mesh.texturedRect(linearTextureSetup(texture), positionX, positionY, width, height, tint);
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
        mesh.roundedTexturedRect(linearTextureSetup(texture), positionX, positionY, width, height, cornerRadius, tint, textureU0, textureV0, textureU1, textureV1);
    }

    /**
     * Draws the blurred frame behind a rounded rectangle. The blur is requested for this frame, and the texture covers
     * the rectangle at the frame position it occupies on screen. Draws nothing when the blur is unavailable.
     *
     * @param positionX    local left
     * @param positionY    local top
     * @param width        local width
     * @param height       local height
     * @param cornerRadius corner radius
     * @param tint         packed ARGB tint whose alpha fades the backdrop
     */
    @Override
    public void backdrop(float positionX, float positionY, float width, float height, float cornerRadius, int tint) {
        if (width < 1e-3f || height < 1e-3f || ARGB.alpha(tint) == 0 || !BackdropBlur.INSTANCE.request()) {
            return;
        }
        Matrix3x2f pose = mesh.pose();
        Vector2f topLeft = pose.transformPosition(positionX, positionY, new Vector2f());
        Vector2f bottomRight = pose.transformPosition(positionX + width, positionY + height, new Vector2f());
        Window window = Minecraft.getInstance().getWindow();
        float guiWidth = window.getGuiScaledWidth();
        float guiHeight = window.getGuiScaledHeight();
        mesh.roundedTexturedRect(BackdropBlur.INSTANCE.textureSetup(), positionX, positionY, width, height, cornerRadius, tint,
            topLeft.x / guiWidth, 1f - topLeft.y / guiHeight, bottomRight.x / guiWidth, 1f - bottomRight.y / guiHeight);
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
        pushPose();
        translatePose(positionX, positionY);
        blitSprite((MinecraftAsset) spriteRef, 0, 0, Math.max(1, Math.round(width)), Math.max(1, Math.round(height)), tint);
        popPose();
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
        pushPose();
        translatePose(positionX, positionY);
        int drawWidth = Math.max(1, Math.round(width));
        int drawHeight = Math.max(1, Math.round(height));
        MinecraftAsset asset = (MinecraftAsset) spriteRef;
        TextureAtlasSprite sprite = asset.sprite();
        if (asset.scaling() instanceof GuiSpriteScaling.Stretch) {
            blitSpriteRegion(sprite, textureWidth, textureHeight, sourceX, sourceY, drawWidth, drawHeight, OPAQUE_WHITE);
        } else {
            pushScissor(0, 0, drawWidth, drawHeight);
            blitSprite(asset, -sourceX, -sourceY, textureWidth, textureHeight, OPAQUE_WHITE);
            popScissor();
        }
        popPose();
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
            drawComponent(Component.literal(amount), originX + 19 - 2 - minecraft.font.width(amount), originY + 6 + 2,
                    scaleColorAlpha(OPAQUE_WHITE, alpha), true);
        }
    }

    private void blitSprite(MinecraftAsset asset, int positionX, int positionY, int width, int height, int color) {
        TextureAtlasSprite sprite = asset.sprite();
        switch (asset.scaling()) {
            case GuiSpriteScaling.Stretch stretch -> blitStretchedSprite(sprite, positionX, positionY, width, height, color);
            case GuiSpriteScaling.Tile tile -> blitTiledSprite(sprite, positionX, positionY, width, height, tile.width(), tile.height(), color);
            case GuiSpriteScaling.NineSlice nineSlice -> blitNineSlicedSprite(sprite, nineSlice, positionX, positionY, width, height, color);
            default -> { }
        }
    }

    private void fillItemRect(int left, int top, int width, int height, int color, float alpha) {
        int tint = scaleColorAlpha(color, alpha);
        fillRect(left, top, width, height, tint, tint);
    }

    /**
     * Advances the draw context to a new stratum so the following elements paint above the previous ones.
     */
    protected abstract void nextStratum();

    /**
     * Pushes a copy of the current pose onto the draw context's pose stack.
     */
    protected abstract void pushPose();

    /**
     * Pops the pose pushed by {@link #pushPose()}.
     */
    protected abstract void popPose();

    /**
     * Translates the current pose.
     *
     * @param translateX horizontal offset in local units
     * @param translateY vertical offset in local units
     */
    protected abstract void translatePose(float translateX, float translateY);

    /**
     * Scales the current pose.
     *
     * @param scaleX horizontal factor
     * @param scaleY vertical factor
     */
    protected abstract void scalePose(float scaleX, float scaleY);

    /**
     * Resets the current pose to identity.
     */
    protected abstract void resetPose();

    /**
     * Clips the following elements to a screen-space rectangle.
     *
     * @param left   screen left
     * @param top    screen top
     * @param right  screen right
     * @param bottom screen bottom
     */
    protected abstract void enableScissor(int left, int top, int right, int bottom);

    /**
     * Removes the most recent scissor.
     */
    protected abstract void disableScissor();

    /**
     * Draws a resolved text line with the vanilla text renderer.
     *
     * @param text      the text line
     * @param positionX left origin
     * @param positionY layout line top
     * @param color     packed ARGB
     * @param shadow    whether vanilla shadow is drawn
     */
    protected abstract void drawTextLine(MinecraftTextLine text, float positionX, float positionY, int color, boolean shadow);

    /**
     * Draws a component with the vanilla text renderer.
     *
     * @param text      the component
     * @param positionX left origin
     * @param positionY layout line top
     * @param color     packed ARGB
     * @param shadow    whether vanilla shadow is drawn
     */
    protected abstract void drawComponent(Component text, float positionX, float positionY, int color, boolean shadow);

    /**
     * Draws a formatted sequence with the vanilla text renderer.
     *
     * @param text      the formatted sequence
     * @param positionX left origin
     * @param positionY layout line top
     * @param color     packed ARGB
     * @param shadow    whether vanilla shadow is drawn
     */
    protected abstract void drawSequence(FormattedCharSequence text, float positionX, float positionY, int color, boolean shadow);

    /**
     * Draws an item that has no player to use for animation.
     *
     * @param stack     the item stack
     * @param originX   left origin
     * @param originY   top origin
     */
    protected abstract void drawFakeItem(ItemStack stack, int originX, int originY);

    /**
     * Draws an item animated for the player.
     *
     * @param player  the local player
     * @param stack   the item stack
     * @param originX left origin
     * @param originY top origin
     * @param seed    per-item animation seed
     */
    protected abstract void drawItem(LocalPlayer player, ItemStack stack, int originX, int originY, int seed);

    /**
     * Builds the linearly filtered texture setup for a texture.
     *
     * @param texture the texture reference
     * @return the texture setup
     */
    protected abstract TextureSetup linearTextureSetup(TextureRef texture);

    /**
     * Blits part of a sprite stretched over the destination rectangle.
     *
     * @param sprite        the sprite
     * @param textureWidth  width of the full sprite texture
     * @param textureHeight height of the full sprite texture
     * @param sourceX       left of the source region
     * @param sourceY       top of the source region
     * @param drawWidth     destination width
     * @param drawHeight    destination height
     * @param color         packed ARGB tint
     */
    protected abstract void blitSpriteRegion(TextureAtlasSprite sprite, int textureWidth, int textureHeight, int sourceX, int sourceY, int drawWidth, int drawHeight, int color);

    /**
     * Blits a sprite stretched over the destination rectangle.
     *
     * @param sprite   the sprite
     * @param positionX destination left
     * @param positionY destination top
     * @param width    destination width
     * @param height   destination height
     * @param color    packed ARGB tint
     */
    protected abstract void blitStretchedSprite(TextureAtlasSprite sprite, int positionX, int positionY, int width, int height, int color);

    /**
     * Blits a sprite tiled over the destination rectangle.
     *
     * @param sprite     the sprite
     * @param positionX  destination left
     * @param positionY  destination top
     * @param width      destination width
     * @param height     destination height
     * @param tileWidth  width of one tile
     * @param tileHeight height of one tile
     * @param color      packed ARGB tint
     */
    protected abstract void blitTiledSprite(TextureAtlasSprite sprite, int positionX, int positionY, int width, int height, int tileWidth, int tileHeight, int color);

    /**
     * Blits a nine-sliced sprite over the destination rectangle.
     *
     * @param sprite     the sprite
     * @param nineSlice  the nine-slice metadata
     * @param positionX  destination left
     * @param positionY  destination top
     * @param width      destination width
     * @param height     destination height
     * @param color      packed ARGB tint
     */
    protected abstract void blitNineSlicedSprite(TextureAtlasSprite sprite, GuiSpriteScaling.NineSlice nineSlice, int positionX, int positionY, int width, int height, int color);
}
