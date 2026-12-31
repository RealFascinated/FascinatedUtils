package cc.fascinated.fascinatedutils.platform.gui;

import net.minecraft.resources.Identifier;

/**
 * Resolves an asset name once for drawing as a standalone texture or a GUI sprite.
 *
 * @param identifier the resolved Minecraft resource identifier
 */
public record MinecraftAsset(Identifier identifier) implements TextureRef, SpriteRef {
    public MinecraftAsset(AssetId assetId) {
        this(Identifier.fromNamespaceAndPath(assetId.namespace(), assetId.path()));
    }

    /**
     * Reads a game asset name without changing Minecraft's identifier parsing rules.
     *
     * @param source the name, with an optional namespace
     * @return the asset name, or null if the name is invalid
     */
    public static AssetId parse(String source) {
        Identifier identifier = Identifier.tryParse(source);
        return identifier == null ? null : id(identifier);
    }

    public static AssetId id(Identifier identifier) {
        return new AssetId(identifier.getNamespace(), identifier.getPath());
    }
}
