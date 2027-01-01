package cc.fascinated.fascinatedutils.renderer.text.atlas;

import cc.fascinated.fascinatedutils.renderer.texture.LinearTextureSetup;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.TextureResources;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Glyph atlas for Minecraft 26.4.1, uploaded as {@link TextureResources} because the vanilla dynamic texture is gone.
 */
public class GlyphAtlas extends AbstractGlyphAtlas {
    private static final GlyphAtlas REGULAR = new GlyphAtlas("font/inter_regular.ttf");
    private static final GlyphAtlas BOLD = new GlyphAtlas("font/inter_bold.ttf");

    private final List<TextureResources> textures = new ArrayList<>();

    private GlyphAtlas(String resourcePath) {
        super(resourcePath);
    }

    public static GlyphAtlas get(boolean bold) {
        return bold ? BOLD : REGULAR;
    }

    @Override
    protected TextureSetup uploadAtlas(Supplier<String> label, NativeImage image) {
        TextureResources texture = TextureResources.from2dImage(label, image);
        image.close();
        textures.add(texture);
        return LinearTextureSetup.of(texture);
    }
}
