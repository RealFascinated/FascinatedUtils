package cc.fascinated.fascinatedutils.platform.gui.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Registers UI sprites through {@link DynamicTextureRegistry} on Minecraft 26.4.1, which frees the GPU textures it uploads.
 */
public class MinecraftUiTextureLoader extends AbstractMinecraftUiTextureLoader {
    @Override
    protected void registerTexture(Minecraft minecraft, Identifier spriteId, NativeImage image) {
        DynamicTextureRegistry.INSTANCE.register(spriteId, spriteId::toString, image);
    }
}
