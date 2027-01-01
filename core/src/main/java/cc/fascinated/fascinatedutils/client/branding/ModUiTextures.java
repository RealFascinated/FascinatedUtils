package cc.fascinated.fascinatedutils.client.branding;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleIcons;
import lombok.Getter;

@Getter
public enum ModUiTextures {
    ARROWS_MOVE("ui/arrows-move"),
    ARROW_LEFT("ui/arrow-left"),
    CHECK("ui/check"),
    CHEVRON_DOWN("ui/chevron-down"),
    CHEVRON_LEFT("ui/chevron-left"),
    CHEVRON_RIGHT("ui/chevron-right"),
    COPY("ui/copy"),
    DEVICE_FLOPPY("ui/device-floppy"),
    LAYOUT_GRID("ui/layout-grid"),
    MESSAGE_CIRCLE("ui/message-circle"),
    NAVIGATION("ui/navigation"),
    PENCIL("ui/pencil"),
    PHOTO("ui/photo"),
    PLUS("ui/plus"),
    REFRESH("ui/refresh"),
    SEARCH("ui/search"),
    SETTINGS("ui/settings"),
    TRASH("ui/trash"),
    USER_CIRCLE("ui/user-circle"),
    WARNING("ui/warning"),
    X("ui/x"),
    ;

    private final AssetId asset;
    private TextureRef texture;
    private SpriteRef sprite;

    ModUiTextures(String spritePath) {
        this.asset = new AssetId(BuildInfo.MOD_ID, spritePath);
    }

    public TextureRef texture() {
        return texture;
    }

    public SpriteRef sprite() {
        return sprite;
    }

    /**
     * Creates handles before the first resource reload so UI built during initialization can retain them.
     *
     * @param assets the GUI resource handles
     */
    public static void initialize(GuiAssets assets) {
        for (ModUiTextures icon : values()) {
            icon.texture = assets.texture(icon.asset);
            icon.sprite = assets.sprite(icon.asset);
        }
        ModuleIcons.INSTANCE.initialize(assets);
    }
}
