package cc.fascinated.fascinatedutils.platform.gui.texture;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleIcons;
import com.mojang.blaze3d.platform.NativeImage;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.InputStream;

/**
 * Uploads the mod's UI sprites as standalone Minecraft textures, so the GUI renderer can draw them through the linear-sampled path.
 * Owns the Minecraft texture manager calls that {@link ModUiTextures} used to make itself.
 */
@Slf4j
@UtilityClass
public class MinecraftUiTextureLoader {

    /**
     * Pre-load every UI sprite as a standalone {@link DynamicTexture} registered in the
     * {@link net.minecraft.client.renderer.texture.TextureManager} under its sprite identifier.
     *
     * <p>Must be called on the Minecraft main thread after the render device is initialised
     * (e.g. from the resource reload listener). Once registered, the renderer finds the texture through
     * {@code TextureManager.getTexture} and draws it through the linear-sampled mesh path.
     *
     * @param minecraft the active Minecraft instance
     */
    public static void loadTextures(Minecraft minecraft) {
        for (ModUiTextures sprite : ModUiTextures.values()) {
            registerSprite(minecraft, MinecraftAsset.identifier(sprite.getAsset()));
        }
        ModuleIcons.INSTANCE.loadTextures(asset -> registerSprite(minecraft, MinecraftAsset.identifier(asset)));
    }

    /**
     * Loads one sprite PNG as a standalone texture registered under its own identifier.
     *
     * @param minecraft the active Minecraft instance
     * @param spriteId  sprite identifier whose PNG lives under {@code textures/gui/sprites/}
     */
    private static void registerSprite(Minecraft minecraft, Identifier spriteId) {
        Identifier resourceId = Identifier.fromNamespaceAndPath(
                BuildInfo.MOD_ID, "textures/gui/sprites/" + spriteId.getPath() + ".png");
        try {
            Resource resource = minecraft.getResourceManager().getResourceOrThrow(resourceId);
            try (InputStream stream = resource.open()) {
                NativeImage image = NativeImage.read(stream);
                try {
                    DynamicTexture texture = new DynamicTexture(spriteId::toString, image);
                    texture.upload();
                    image.close();
                    minecraft.getTextureManager().register(spriteId, texture);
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
