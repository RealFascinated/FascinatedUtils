package cc.fascinated.fascinatedutils.platform.gui.texture;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleIcons;
import com.mojang.blaze3d.platform.NativeImage;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.InputStream;

/**
 * Uploads the mod's UI sprites as standalone Minecraft textures, so the GUI renderer can draw them through the linear-sampled path.
 * Owns the Minecraft texture manager calls that {@link ModUiTextures} used to make itself. Each version supplies how one
 * decoded sprite becomes a registered texture through {@link #registerTexture(Minecraft, Identifier, NativeImage)}.
 */
@Slf4j
public abstract class AbstractMinecraftUiTextureLoader {

    /**
     * Pre-load every UI sprite as a standalone texture registered in the texture manager under its sprite identifier.
     *
     * <p>Must be called on the Minecraft main thread after the render device is initialised
     * (e.g. from the resource reload listener). Once registered, the renderer finds the texture through
     * {@code TextureManager.getTexture} and draws it through the linear-sampled mesh path.
     *
     * @param minecraft the active Minecraft instance
     */
    public void loadTextures(Minecraft minecraft) {
        for (ModUiTextures sprite : ModUiTextures.values()) {
            registerSprite(minecraft, MinecraftAsset.identifier(sprite.getAsset()));
        }
        ModuleIcons.INSTANCE.loadTextures(asset -> registerSprite(minecraft, MinecraftAsset.identifier(asset)));
    }

    /**
     * Registers one decoded sprite image as a texture under the sprite identifier. The caller closes the image after this
     * returns, so an implementation must not keep a reference to it beyond the upload.
     *
     * @param minecraft the active Minecraft instance
     * @param spriteId  the sprite identifier the texture is registered under
     * @param image     the decoded sprite pixels
     */
    protected abstract void registerTexture(Minecraft minecraft, Identifier spriteId, NativeImage image);

    /**
     * Loads one sprite PNG and registers it under its own identifier. A sprite that fails to load is logged and skipped.
     *
     * @param minecraft the active Minecraft instance
     * @param spriteId  sprite identifier whose PNG lives under {@code textures/gui/sprites/}
     */
    private void registerSprite(Minecraft minecraft, Identifier spriteId) {
        Identifier resourceId = Identifier.fromNamespaceAndPath(
                BuildInfo.MOD_ID, "textures/gui/sprites/" + spriteId.getPath() + ".png");
        try {
            Resource resource = minecraft.getResourceManager().getResourceOrThrow(resourceId);
            try (InputStream stream = resource.open()) {
                NativeImage image = NativeImage.read(stream);
                try {
                    registerTexture(minecraft, spriteId, image);
                } finally {
                    image.close();
                }
            }
        } catch (Exception exception) {
            log.error("Failed to load UI sprite {}", spriteId, exception);
        }
    }
}
