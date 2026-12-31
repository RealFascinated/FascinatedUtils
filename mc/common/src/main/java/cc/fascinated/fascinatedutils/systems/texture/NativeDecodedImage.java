package cc.fascinated.fascinatedutils.systems.texture;

import cc.fascinated.fascinatedutils.platform.gui.texture.DecodedImage;
import com.mojang.blaze3d.platform.NativeImage;

/**
 * A decoded game image handed to the texture sink, which takes ownership of it.
 *
 * @param image the decoded pixels
 */
public record NativeDecodedImage(NativeImage image) implements DecodedImage {

    @Override
    public int width() {
        return image.getWidth();
    }

    @Override
    public int height() {
        return image.getHeight();
    }

    @Override
    public long byteSize() {
        return (long) image.getWidth() * image.getHeight() * image.format().components();
    }

    @Override
    public void close() {
        image.close();
    }
}
