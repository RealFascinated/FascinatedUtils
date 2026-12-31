package cc.fascinated.fascinatedutils.client;

import cc.fascinated.fascinatedutils.platform.gui.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.TextureRef;
import cc.fascinated.fascinatedutils.platform.gui.SpriteRef;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import com.mojang.blaze3d.platform.NativeImage;
import lombok.Getter;
import cc.fascinated.fascinatedutils.systems.modules.ModuleIcons;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.InputStream;

@Slf4j
@Getter
public enum ModUiTextures {
    CLOSE("ui/close"),
    BACK("ui/back"),
    RESET("ui/reset"),
    TRASH("ui/trash"),
    CHECK("ui/check"),
    SETTINGS("ui/settings"),
    CHEVRON_RIGHT("ui/keyboard_arrow_right"),
    CHEVRON_LEFT("ui/keyboard_arrow_left"),
    EDIT("ui/edit"),
    SUNNY("ui/sunny"),
    ADD("ui/add"),
    WARNING("ui/warning"),
    COPY("ui/copy"),
    IMAGE("ui/image"),
    SAVE("ui/save"),
    ;

    private final AssetId asset;
    private TextureRef texture;
    private SpriteRef sprite;

    ModUiTextures(String spritePath) {
        this.asset = new AssetId(BuildInfo.MOD_ID, spritePath);
    }

    public TextureRef texture() {
        return texture;
    }

    public SpriteRef sprite() {
        return sprite;
    }

    /**
     * Creates handles before the first resource reload so UI built during initialization can retain them.
     *
     * @param assets the GUI resource handles
     */
    public static void initialize(GuiAssets assets) {
        for (ModUiTextures icon : values()) {
            icon.texture = assets.texture(icon.asset);
            icon.sprite = assets.sprite(icon.asset);
        }
        ModuleIcons.INSTANCE.initialize(assets);
    }

    /**
     * Pre-load every UI sprite as a standalone {@link DynamicTexture} registered in the
     * {@link net.minecraft.client.renderer.texture.TextureManager} under its sprite identifier.
     *
     * <p>Must be called on the Minecraft main thread after the render device is initialised
     * (e.g. from the {@code CLIENT_STARTED} lifecycle event). Once registered,
     * {@code Renderer2D.drawTexture} finds the texture via {@code TextureManager.getTexture} and
     * draws it through the linear-sampled mesh path.
     *
     * @param mc the active Minecraft instance
     */
    public static void loadTextures(Minecraft mc) {
        for (ModUiTextures sprite : values()) {
            registerSprite(mc, MinecraftAsset.identifier(sprite.asset));
        }
        ModuleIcons.INSTANCE.loadTextures(asset -> registerSprite(mc, MinecraftAsset.identifier(asset)));
    }

    /**
     * Loads one sprite PNG as a standalone texture registered under its own identifier.
     *
     * @param mc       the active Minecraft instance
     * @param spriteId sprite identifier whose PNG lives under {@code textures/gui/sprites/}
     */
    public static void registerSprite(Minecraft mc, Identifier spriteId) {
        Identifier resourceId = Identifier.fromNamespaceAndPath(
                BuildInfo.MOD_ID, "textures/gui/sprites/" + spriteId.getPath() + ".png");
        try {
            Resource resource = mc.getResourceManager().getResourceOrThrow(resourceId);
            try (InputStream stream = resource.open()) {
                NativeImage image = NativeImage.read(stream);
                try {
                    DynamicTexture texture = new DynamicTexture(spriteId::toString, image);
                    texture.upload();
                    image.close();
                    mc.getTextureManager().register(spriteId, texture);
                } catch (Exception exception) {
                    image.close();
                    throw exception;
                }
            }
        } catch (Exception exception) {
            log.error("Failed to load UI sprite {}", spriteId, exception);
        }
    }
}
