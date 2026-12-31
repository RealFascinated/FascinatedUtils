package cc.fascinated.fascinatedutils.systems.modules.impl.bossbar.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.hud.view.BossBarView;
import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import net.kyori.adventure.text.Component;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.RichTextNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ColumnNode;
import cc.fascinated.fascinatedutils.gui.node.display.progress.SpriteProgressBarNode;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudComposeContext;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.bossbar.BossbarModule;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BossbarHudPanel extends HudPanel {

    private final BossBarView bossBarView;
    private static final int BAR_WIDTH = (int) BossbarModule.BOSS_BAR_WIDTH;
    private static final int BAR_HEIGHT = 5;
    private static final int NAME_BAR_GAP = 2;
    private static final int ROW_GAP = 3;

    private final SpriteRef[] barBackgroundSprites;
    private final SpriteRef[] barProgressSprites;
    private final SpriteRef[] overlayBackgroundSprites;
    private final SpriteRef[] overlayProgressSprites;

    private static final float PREVIEW_PROGRESS = 0.6f;
    /** Purple, the preview colour, at its position in the game's colour order. */
    private static final int PREVIEW_COLOR_ORDINAL = 5;
    /** The plain progress overlay, at its position in the game's overlay order. */
    private static final int PREVIEW_OVERLAY_ORDINAL = 0;
    private static final float FIRST_ROW_OFFSET = 12f;

    private final BossbarModule bossbarModule;
    private final TextService textService;

    public BossbarHudPanel(BossbarModule bossbarModule, TextService textService, GuiAssets assets, BossBarView bossBarView) {
        super(bossbarModule, textService, "bossbar", BossbarModule.BOSS_BAR_WIDTH);
        this.bossBarView = bossBarView;
        this.bossbarModule = bossbarModule;
        this.textService = textService;
        barBackgroundSprites = sprites(assets, "pink_background", "blue_background", "red_background", "green_background", "yellow_background", "purple_background", "white_background");
        barProgressSprites = sprites(assets, "pink_progress", "blue_progress", "red_progress", "green_progress", "yellow_progress", "purple_progress", "white_progress");
        overlayBackgroundSprites = sprites(assets, "notched_6_background", "notched_10_background", "notched_12_background", "notched_20_background");
        overlayProgressSprites = sprites(assets, "notched_6_progress", "notched_10_progress", "notched_12_progress", "notched_20_progress");
    }

    private static SpriteRef[] sprites(GuiAssets assets, String... names) {
        SpriteRef[] sprites = new SpriteRef[names.length];
        for (int index = 0; index < names.length; index++) {
            sprites[index] = assets.sprite(new AssetId("minecraft", "boss_bar/" + names[index]));
        }
        return sprites;
    }

    @Override
    protected @Nullable UiNode compose(HudComposeContext context) {
        List<BossRow> rows = resolveRows(context.editorMode(), context.canvasHeight());
        if (rows.isEmpty()) {
            return null;
        }
        boolean barHidden = bossbarModule.bossbarHudHideBarGraphic();
        ColumnNode column = new ColumnNode(ROW_GAP);
        for (BossRow row : rows) {
            ColumnNode rowColumn = new ColumnNode(NAME_BAR_GAP).alignX(0.5f);
            rowColumn.addChild(RichTextNode.line(row.name(), context.textShadow()).alignX(0.5f));
            if (!barHidden) {
                SpriteProgressBarNode bar = new SpriteProgressBarNode(row::progress)
                        .addTrackSprite(barBackgroundSprites[row.colorOrdinal()])
                        .addFillSprite(barProgressSprites[row.colorOrdinal()])
                        .alignX(0.5f);
                if (row.overlayOrdinal() > 0) {
                    bar.addTrackSprite(overlayBackgroundSprites[row.overlayOrdinal() - 1]);
                    bar.addFillSprite(overlayProgressSprites[row.overlayOrdinal() - 1]);
                }
                rowColumn.addChild(bar.size(BAR_WIDTH, BAR_HEIGHT));
            }
            column.addChild(rowColumn);
        }
        return column;
    }

    @Override
    protected void hashInputs(HudInputSignature signature) {
        signature.add(bossbarModule.bossbarHudHideBarGraphic());
        bossBarView.hashInto(signature);
    }

    private List<BossRow> resolveRows(boolean editorMode, float canvasHeight) {
        List<BossBarView.Bar> bars = bossBarView.read();
        if (bars.isEmpty()) {
            if (editorMode) {
                return List.of(new BossRow(textService.component(Component.text(hudText("preview_name"))), PREVIEW_PROGRESS, PREVIEW_COLOR_ORDINAL, PREVIEW_OVERLAY_ORDINAL));
            }
            return List.of();
        }

        // Vanilla stops stacking bars a third of the way down the screen; measure that in HUD canvas pixels.
        float maxY = canvasHeight / 3f;
        float stride = bossBarView.lineHeight() + NAME_BAR_GAP + BAR_HEIGHT + ROW_GAP;
        List<BossRow> newRows = new ArrayList<>();
        float yOffset = FIRST_ROW_OFFSET;
        for (BossBarView.Bar bar : bars) {
            if (yOffset >= maxY) {
                break;
            }
            newRows.add(new BossRow(bar.name(), bar.progress(), bar.colorOrdinal(), bar.overlayOrdinal()));
            yOffset += stride;
        }
        return newRows;
    }

    private record BossRow(TextLine name, double progress, int colorOrdinal, int overlayOrdinal) {}
}
