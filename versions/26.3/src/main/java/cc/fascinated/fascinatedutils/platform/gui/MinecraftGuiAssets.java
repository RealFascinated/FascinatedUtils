package cc.fascinated.fascinatedutils.platform.gui;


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
}
