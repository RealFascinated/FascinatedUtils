package cc.fascinated.fascinatedutils.platform.gui.asset;

import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiMetadataSection;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.resources.Identifier;

import static net.minecraft.data.AtlasIds.GUI;

/**
 * Resolves an asset name once for drawing as a standalone texture or a GUI sprite.
 */
public class MinecraftAsset implements TextureRef, SpriteRef {
    @Getter
    @Accessors(fluent = true)
    private final Identifier identifier;
    private AbstractTexture texture;
    private TextureAtlasSprite sprite;
    private GuiSpriteScaling scaling;

    public MinecraftAsset(Identifier identifier) {
        this.identifier = identifier;
    }

    public MinecraftAsset(AssetId assetId) {
        this(identifier(assetId));
    }

    public MinecraftAsset(AssetId assetId, AbstractTexture texture) {
        this(assetId);
        this.texture = texture;
    }

    public AbstractTexture texture() {
        if (texture == null) {
            texture = Minecraft.getInstance().getTextureManager().getTexture(identifier);
        }
        return texture;
    }

    public TextureAtlasSprite sprite() {
        if (sprite == null) {
            sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(GUI).getSprite(identifier);
            scaling = sprite.contents().getAdditionalMetadata(GuiMetadataSection.TYPE).orElse(GuiMetadataSection.DEFAULT).scaling();
        }
        return sprite;
    }

    public GuiSpriteScaling scaling() {
        return scaling;
    }

    void clearResolved() {
        texture = null;
        sprite = null;
        scaling = null;
    }

    public static Identifier identifier(AssetId assetId) {
        return Identifier.fromNamespaceAndPath(assetId.namespace(), assetId.path());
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
