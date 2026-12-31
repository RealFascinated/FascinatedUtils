package cc.fascinated.fascinatedutils.platform.gui.asset;

import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;

/**
 * Resolves asset names to handles for use during drawing.
 */
public interface GuiAssets {
    /**
     * Resolves a texture.
     *
     * @param assetId the texture asset name
     * @return the resolved texture handle
     */
    TextureRef texture(AssetId assetId);

    /**
     * Resolves a GUI atlas sprite.
     *
     * @param assetId the sprite asset name
     * @return the resolved sprite handle
     */
    SpriteRef sprite(AssetId assetId);
}
