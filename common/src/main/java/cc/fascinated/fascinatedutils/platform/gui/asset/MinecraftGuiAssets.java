package cc.fascinated.fascinatedutils.platform.gui.asset;


import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import java.util.HashMap;
import java.util.Map;

/**
 * Keeps stable handles across resource reloads. Resolution is lazy so handles can be created during mod initialization.
 */
public class MinecraftGuiAssets implements GuiAssets {
    private final Map<AssetId, MinecraftAsset> assets = new HashMap<>();

    @Override
    public TextureRef texture(AssetId assetId) {
        return assets.computeIfAbsent(assetId, MinecraftAsset::new);
    }

    @Override
    public SpriteRef sprite(AssetId assetId) {
        return assets.computeIfAbsent(assetId, MinecraftAsset::new);
    }

    /**
     * Drops resource-dependent data while retaining the handles held by existing nodes.
     */
    public void clearResolvedAssets() {
        assets.values().forEach(MinecraftAsset::clearResolved);
    }

    /**
     * Drops the resolved texture of one asset, so its next draw resolves the texture registered under the name now.
     * Called whenever a texture is registered or released under that name.
     *
     * @param assetId the asset whose resolved data should be dropped; ignored when no handle exists
     */
    public void clearResolved(AssetId assetId) {
        MinecraftAsset asset = assets.get(assetId);
        if (asset != null) {
            asset.clearResolved();
        }
    }
}
