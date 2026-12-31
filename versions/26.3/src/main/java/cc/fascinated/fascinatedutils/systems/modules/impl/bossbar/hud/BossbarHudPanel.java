package cc.fascinated.fascinatedutils.systems.modules.impl.bossbar.hud;

import cc.fascinated.fascinatedutils.platform.gui.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.SpriteRef;
import cc.fascinated.fascinatedutils.platform.gui.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.AdventureText;
import net.kyori.adventure.text.Component;
import cc.fascinated.fascinatedutils.gui.core.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.RichTextNode;
import cc.fascinated.fascinatedutils.gui.node.layout.ColumnNode;
import cc.fascinated.fascinatedutils.gui.node.display.SpriteProgressBarNode;
import cc.fascinated.fascinatedutils.mixin.bossbar.BossHealthOverlayEventsAccessor;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudComposeContext;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudInputSignature;
import cc.fascinated.fascinatedutils.systems.hud.layout.HudLayoutCanvas;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.bossbar.BossbarModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.world.BossEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoubleSupplier;

public class BossbarHudPanel extends HudPanel {

    private static final int BAR_WIDTH = (int) BossbarModule.BOSS_BAR_WIDTH;
    private static final int BAR_HEIGHT = 5;
    private static final int NAME_BAR_GAP = 2;
    private static final int ROW_GAP = 3;

    private static final SpriteRef[] BAR_BACKGROUND_SPRITES = {new MinecraftAsset(new AssetId("minecraft", "boss_bar/pink_background")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/blue_background")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/red_background")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/green_background")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/yellow_background")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/purple_background")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/white_background"))};
    private static final SpriteRef[] BAR_PROGRESS_SPRITES = {new MinecraftAsset(new AssetId("minecraft", "boss_bar/pink_progress")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/blue_progress")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/red_progress")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/green_progress")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/yellow_progress")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/purple_progress")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/white_progress"))};
    private static final SpriteRef[] OVERLAY_BACKGROUND_SPRITES = {new MinecraftAsset(new AssetId("minecraft", "boss_bar/notched_6_background")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/notched_10_background")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/notched_12_background")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/notched_20_background"))};
    private static final SpriteRef[] OVERLAY_PROGRESS_SPRITES = {new MinecraftAsset(new AssetId("minecraft", "boss_bar/notched_6_progress")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/notched_10_progress")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/notched_12_progress")), new MinecraftAsset(new AssetId("minecraft", "boss_bar/notched_20_progress"))};

    private static final float PREVIEW_PROGRESS = 0.6f;
    private static final float FIRST_ROW_OFFSET = 12f;

    private final BossbarModule bossbarModule;

    public BossbarHudPanel(BossbarModule bossbarModule) {
        super(bossbarModule, "bossbar", BossbarModule.BOSS_BAR_WIDTH);
        this.bossbarModule = bossbarModule;
    }

    @Override
    protected @Nullable UiNode compose(HudComposeContext context) {
        List<BossRow> rows = resolveRows(context.editorMode());
        if (rows.isEmpty()) {
            return null;
        }
        boolean barHidden = bossbarModule.bossbarHudHideBarGraphic();
        ColumnNode column = new ColumnNode(ROW_GAP);
        for (BossRow row : rows) {
            ColumnNode rowColumn = new ColumnNode(NAME_BAR_GAP).alignX(0.5f);
            rowColumn.addChild(RichTextNode.line(row.name(), context.textShadow()).alignX(0.5f));
            if (!barHidden) {
                SpriteProgressBarNode bar = new SpriteProgressBarNode(row.progress())
                        .addTrackSprite(BAR_BACKGROUND_SPRITES[row.colorOrdinal()])
                        .addFillSprite(BAR_PROGRESS_SPRITES[row.colorOrdinal()])
                        .alignX(0.5f);
                if (row.overlayOrdinal() > 0) {
                    bar.addTrackSprite(OVERLAY_BACKGROUND_SPRITES[row.overlayOrdinal() - 1]);
                    bar.addFillSprite(OVERLAY_PROGRESS_SPRITES[row.overlayOrdinal() - 1]);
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
        Minecraft minecraft = Minecraft.getInstance();
        Map<UUID, LerpingBossEvent> events = ((BossHealthOverlayEventsAccessor) minecraft.gui.hud.getBossOverlay()).getEvents();
        float maxY = HudLayoutCanvas.height() / 3f;
        float stride = minecraft.font.lineHeight + NAME_BAR_GAP + BAR_HEIGHT + ROW_GAP;
        float yOffset = FIRST_ROW_OFFSET;
        // Progress is read live by the bar, so only what changes the rows' content or count is hashed.
        for (BossEvent event : events.values()) {
            if (yOffset >= maxY) {
                break;
            }
            signature.add(event.getName()).add(event.getColor().ordinal()).add(event.getOverlay().ordinal());
            yOffset += stride;
        }
    }

    private List<BossRow> resolveRows(boolean editorMode) {
        Minecraft minecraft = Minecraft.getInstance();
        Map<UUID, LerpingBossEvent> events = ((BossHealthOverlayEventsAccessor) minecraft.gui.hud.getBossOverlay()).getEvents();
        if (events.isEmpty()) {
            if (editorMode) {
                return List.of(new BossRow(AdventureText.line(Component.text(hudText("preview_name"))), () -> PREVIEW_PROGRESS, BossEvent.BossBarColor.PURPLE.ordinal(), BossEvent.BossBarOverlay.PROGRESS.ordinal()));
            }
            return List.of();
        }

        // Vanilla stops stacking bars a third of the way down the screen; measure that in HUD canvas pixels.
        float maxY = HudLayoutCanvas.height() / 3f;
        float stride = minecraft.font.lineHeight + NAME_BAR_GAP + BAR_HEIGHT + ROW_GAP;
        List<BossRow> newRows = new ArrayList<>();
        float yOffset = FIRST_ROW_OFFSET;
        for (BossEvent event : events.values()) {
            if (yOffset >= maxY) {
                break;
            }
            newRows.add(new BossRow(new MinecraftTextLine(event.getName()), event::getProgress, event.getColor().ordinal(), event.getOverlay().ordinal()));
            yOffset += stride;
        }
        return newRows;
    }

    private record BossRow(TextLine name, DoubleSupplier progress, int colorOrdinal, int overlayOrdinal) {}
}
