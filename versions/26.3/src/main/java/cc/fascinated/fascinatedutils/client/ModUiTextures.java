package cc.fascinated.fascinatedutils.client;

import cc.fascinated.fascinatedutils.platform.gui.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.TextureRef;
import cc.fascinated.fascinatedutils.platform.gui.SpriteRef;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.systems.modules.ModuleIcons;
import lombok.Getter;

@Getter
public enum ModUiTextures {
    CLOSE("ui/close"),
    BACK("ui/back"),
    RESET("ui/reset"),
    TRASH("ui/trash"),
    CHECK("ui/check"),
    SETTINGS("ui/settings"),
    CHEVRON_RIGHT("ui/keyboard_arrow_right"),
    CHEVRON_LEFT("ui/keyboard_arrow_left"),
    EDIT("ui/edit"),
    SUNNY("ui/sunny"),
    ADD("ui/add"),
    WARNING("ui/warning"),
    COPY("ui/copy"),
    IMAGE("ui/image"),
    SAVE("ui/save"),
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
