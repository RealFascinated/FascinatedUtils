package cc.fascinated.fascinatedutils.systems.texture;

import cc.fascinated.fascinatedutils.platform.gui.DecodedImage;
import com.mojang.blaze3d.platform.NativeImage;

/**
 * A decoded game image handed to the texture sink, which takes ownership of it.
 *
 * @param image the decoded pixels
 */
public record NativeDecodedImage(NativeImage image) implements DecodedImage {
}
