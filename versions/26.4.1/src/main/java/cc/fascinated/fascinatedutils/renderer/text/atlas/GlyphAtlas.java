package cc.fascinated.fascinatedutils.renderer.text.atlas;

import cc.fascinated.fascinatedutils.renderer.texture.LinearTextureSetup;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.TextureResources;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Glyph atlas for Minecraft 26.4.1, uploaded as {@link TextureResources} because the vanilla dynamic texture is gone.
 */
public class GlyphAtlas extends AbstractGlyphAtlas {
    private static final GlyphAtlas REGULAR = new GlyphAtlas("font/inter_regular.ttf");
    private static final GlyphAtlas BOLD = new GlyphAtlas("font/inter_bold.ttf");

    @Nullable
    private TextureResources texture;

    private GlyphAtlas(String resourcePath) {
        super(resourcePath);
    }

    public static GlyphAtlas get(boolean bold) {
        return bold ? BOLD : REGULAR;
    }

    @Override
    protected TextureSetup uploadAtlas(Supplier<String> label, NativeImage image) {
        texture = TextureResources.from2dImage(label, image);
        image.close();
        return LinearTextureSetup.of(texture);
    }
}
