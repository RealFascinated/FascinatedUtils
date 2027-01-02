package cc.fascinated.fascinatedutils.client.branding;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureRef;
import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import lombok.Getter;

@Getter
public enum ModUiTextures {
    ACTIVITY("ui/activity"),
    ARROW_LEFT("ui/arrow-left"),
    ARROWS_MOVE("ui/arrows-move"),
    BACKPACK("ui/backpack"),
    BOLT("ui/bolt"),
    BULB("ui/bulb"),
    CALENDAR("ui/calendar"),
    CHECK("ui/check"),
    CHEVRON_DOWN("ui/chevron-down"),
    CHEVRON_LEFT("ui/chevron-left"),
    CHEVRON_RIGHT("ui/chevron-right"),
    CHEVRON_UP("ui/chevron-up"),
    CLOCK("ui/clock"),
    CLOCK_EDIT("ui/clock-edit"),
    CLOUD("ui/cloud"),
    COMPASS("ui/compass"),
    COPY("ui/copy"),
    CPU("ui/cpu"),
    CUBE("ui/cube"),
    DATABASE("ui/database"),
    DEVICE_FLOPPY("ui/device-floppy"),
    DROPLET("ui/droplet"),
    EYE("ui/eye"),
    EYE_SEARCH("ui/eye-search"),
    FLASK("ui/flask"),
    GAUGE("ui/gauge"),
    HEART("ui/heart"),
    HEART_BROKEN("ui/heart-broken"),
    LAYOUT_GRID("ui/layout-grid"),
    LAYOUT_NAVBAR("ui/layout-navbar"),
    LIST_NUMBERS("ui/list-numbers"),
    MAP_PIN("ui/map-pin"),
    MESSAGE_2("ui/message-2"),
    MESSAGE_CIRCLE("ui/message-circle"),
    MESSAGES("ui/messages"),
    MOUSE("ui/mouse"),
    MUSIC("ui/music"),
    NAVIGATION("ui/navigation"),
    PACKAGE("ui/package"),
    PALETTE("ui/palette"),
    PENCIL("ui/pencil"),
    PHOTO("ui/photo"),
    PLUS("ui/plus"),
    REFRESH("ui/refresh"),
    RULER_MEASURE("ui/ruler-measure"),
    RUN("ui/run"),
    SEARCH("ui/search"),
    SERVER("ui/server"),
    SETTINGS("ui/settings"),
    SHIELD("ui/shield"),
    SPARKLES("ui/sparkles"),
    TRANSLATE("ui/translate"),
    TRASH("ui/trash"),
    TYPOGRAPHY("ui/typography"),
    USER_CIRCLE("ui/user-circle"),
    VOLUME("ui/volume"),
    WIFI("ui/wifi"),
    WORLD("ui/world"),
    X("ui/x"),
    ZOOM_IN("ui/zoom-in"),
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
    }
}
