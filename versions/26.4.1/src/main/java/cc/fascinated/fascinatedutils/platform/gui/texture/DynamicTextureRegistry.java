package cc.fascinated.fascinatedutils.platform.gui.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Registers decoded images as GPU textures on Minecraft's texture manager. The texture manager does not free the GPU
 * resources of externally provided handles, so this registry owns them: replacing or releasing an identifier closes
 * the textures it previously uploaded there. Used only on the client thread.
 */
public class DynamicTextureRegistry {
    /**
     * The registry shared by every upload of this target, because the texture manager is one per client.
     */
    public static final DynamicTextureRegistry INSTANCE = new DynamicTextureRegistry();

    private final Map<Identifier, TextureResources> resourcesById = new HashMap<>();

    /**
     * Uploads the image and registers it under the identifier, closing the texture that was registered there before.
     * The image is copied to the GPU, so the caller keeps ownership of it.
     *
     * @param identifier the identifier the texture is registered under
     * @param label      the debug label of the GPU texture
     * @param image      the pixels to upload
     */
    public void register(Identifier identifier, Supplier<String> label, NativeImage image) {
        TextureResources resources = TextureResources.from2dImage(label, image);
        Minecraft.getInstance().getTextureManager().registerProvider(identifier, new ExternalTextureProvider(resources));
        TextureResources previous = resourcesById.put(identifier, resources);
        if (previous != null) {
            previous.close();
        }
    }

    /**
     * Removes the texture registered under the identifier and closes its GPU resources.
     *
     * @param identifier the identifier the texture is registered under
     */
    public void release(Identifier identifier) {
        Minecraft.getInstance().getTextureManager().release(identifier);
        TextureResources resources = resourcesById.remove(identifier);
        if (resources != null) {
            resources.close();
        }
    }
}
