package cc.fascinated.fascinatedutils.platform.gui.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Registers UI sprites as standalone {@link DynamicTexture}s on the texture manager of Minecraft 1.21.11 through 26.3.
 */
public class MinecraftUiTextureLoader extends AbstractMinecraftUiTextureLoader {
    @Override
    protected void registerTexture(Minecraft minecraft, Identifier spriteId, NativeImage image) {
        DynamicTexture texture = new DynamicTexture(spriteId::toString, image);
        texture.upload();
        minecraft.getTextureManager().register(spriteId, texture);
    }
}
