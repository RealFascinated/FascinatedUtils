package cc.fascinated.fascinatedutils.systems.modules.impl.coordinates.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.common.color.Colors;
import cc.fascinated.fascinatedutils.common.util.NumberUtils;
import cc.fascinated.fascinatedutils.common.culling.BiomeColors;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.RichTextNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ColumnNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.RowNode;
import cc.fascinated.fascinatedutils.gui.node.layout.frame.WidestNode;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudComposeContext;
import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.hud.anchor.HudAnchorLayout;
import cc.fascinated.fascinatedutils.systems.modules.impl.coordinates.CoordinatesWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.coordinates.CoordinatesWidget.CoordinatesLayout;
import cc.fascinated.fascinatedutils.common.util.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class CoordinatesHudPanel extends HudPanel {

    private static final int COLUMN_GAP = 4;
    private static final String[] COMPASS_DIRECTIONS = {"S", "SE", "E", "NE", "N", "NW", "W", "SW"};
    private static final int PREVIEW_COMPASS_INDEX = 2;
    private static final String COMPASS_TRANSLATION_PREFIX = "alumite.module.coordinateswidget.compass.";
    private static final String PREVIEW_BIOME_ID = "minecraft:river";
    private final PlayerView playerView;

    private final CoordinatesWidget coordinatesWidget;
    private String lastBiomeId;
    private String biomeMarkup;
    private String[] compassLabels;
    private int compassLanguageGeneration;
    private final DisplayedCoordinate displayedX = new DisplayedCoordinate();
    private final DisplayedCoordinate displayedY = new DisplayedCoordinate();
    private final DisplayedCoordinate displayedZ = new DisplayedCoordinate();

    public CoordinatesHudPanel(CoordinatesWidget coordinatesWidget, TextService textService, PlayerView playerView) {
        super(coordinatesWidget, textService, "coordinates", HudHostModule.UTILITY_WIDGET_MIN_WIDTH);
        this.playerView = playerView;
        this.coordinatesWidget = coordinatesWidget;
    }

    private String biomeColoredMiniMessage(String biomeIdRaw) {
        if (biomeIdRaw.equals(lastBiomeId)) {
            return biomeMarkup;
        }
        AssetId biomeId = AssetId.parse(biomeIdRaw);
        String path = biomeId == null ? biomeIdRaw : biomeId.path();
        String label = Arrays.stream(path.replace("_", " ").split(" ")).map(StringUtils::capitalize).collect(Collectors.joining(" "));
        int biomeColorArgb = BiomeColors.colorForBiomeId(biomeId);
        biomeMarkup = "<color:" + Colors.rgbHex(biomeColorArgb) + ">" + escapeMiniMessage(label) + "</color>";
        lastBiomeId = biomeIdRaw;
        return biomeMarkup;
    }

    private static int compassIndexFromYaw(float yawDegrees) {
        // Yaw 0 faces south and grows clockwise (towards west); the compass list runs south, south-east, east, ...
        double heading = -yawDegrees % 360d;
        if (heading < 0d) {
            heading += 360d;
        }
        return (int) Math.floor((heading + 22.5d) / 45d) & 7;
    }

    private String[] translatedCompassLabels() {
        int generation = coordinatesWidget.getTranslator().generation();
        if (compassLabels == null || compassLanguageGeneration != generation) {
            compassLabels = new String[COMPASS_DIRECTIONS.length];
            for (int index = 0; index < COMPASS_DIRECTIONS.length; index++) {
                compassLabels[index] = coordinatesWidget.getTranslator().translate(
                        COMPASS_TRANSLATION_PREFIX + COMPASS_DIRECTIONS[index].toLowerCase(Locale.ROOT));
            }
            compassLanguageGeneration = generation;
        }
        return compassLabels;
    }

    @Override
    protected void hashInputs(HudInputSignature signature) {
        int decimals = Math.round(coordinatesWidget.coordinatesHudBlockDecimals());
        signature.add(decimals).add(coordinatesWidget.coordinatesHudLayout());
        if (!playerView.present()) {
            signature.add(false);
            return;
        }
        signature.add(true)
                .add(displayedX.text(playerView.x(), decimals))
                .add(displayedY.text(playerView.y(), decimals))
                .add(displayedZ.text(playerView.z(), decimals))
                .add(compassIndexFromYaw(playerView.yaw()));
        if (coordinatesWidget.coordinatesHudLayout() != CoordinatesLayout.HORIZONTAL) {
            signature.add(playerView.biome());
        }
    }

    @Override
    protected @Nullable UiNode compose(HudComposeContext context) {
        double coordX;
        double coordY;
        double coordZ;
        String biomeId;
        int facingIndex;
        if (playerView.present()) {
            coordX = playerView.x();
            coordY = playerView.y();
            coordZ = playerView.z();
            biomeId = playerView.biome();
            facingIndex = compassIndexFromYaw(playerView.yaw());
        }
        else if (context.editorMode()) {
            coordX = 12.375;
            coordY = 64.0625;
            coordZ = -8.254;
            biomeId = PREVIEW_BIOME_ID;
            facingIndex = PREVIEW_COMPASS_INDEX;
        }
        else {
            return null;
        }
        int decimals = Math.round(coordinatesWidget.coordinatesHudBlockDecimals());
        RichTextNode xLine = plainLine(context, coordinatesWidget.getTranslator().translate("alumite.module.coordinateswidget.label.x") + displayedX.text(coordX, decimals));
        RichTextNode yLine = plainLine(context, coordinatesWidget.getTranslator().translate("alumite.module.coordinateswidget.label.y") + displayedY.text(coordY, decimals));
        RichTextNode zLine = plainLine(context, coordinatesWidget.getTranslator().translate("alumite.module.coordinateswidget.label.z") + displayedZ.text(coordZ, decimals));
        String[] compassLabels = translatedCompassLabels();
        // The compass column is as wide as the widest direction so the panel does not resize while turning.
        List<RichTextNode> compassCandidates = new ArrayList<>(compassLabels.length);
        for (String compassLabel : compassLabels) {
            compassCandidates.add(plainLine(context, compassLabel));
        }
        WidestNode compassColumn = new WidestNode(compassCandidates);
        compassColumn.addChild(plainLine(context, compassLabels[facingIndex]).alignX(1f));

        RowNode row = new RowNode(COLUMN_GAP).alignX(context.contentAlignment());
        if (coordinatesWidget.coordinatesHudLayout() == CoordinatesLayout.HORIZONTAL) {
            row.addChild(xLine);
            row.addChild(yLine);
            row.addChild(zLine);
        }
        else {
            ColumnNode lines = new ColumnNode(Math.round(HudAnchorLayout.LINE_GAP_PX));
            lines.addChild(xLine);
            lines.addChild(yLine);
            lines.addChild(zLine);
            lines.addChild(context.text(coordinatesWidget.getTranslator().translate("alumite.module.coordinateswidget.label.biome") + biomeColoredMiniMessage(biomeId)));
            row.addChild(lines);
        }
        row.addChild(compassColumn);
        return row;
    }

    private static RichTextNode plainLine(HudComposeContext context, String text) {
        return RichTextNode.literal(text, context.textShadow());
    }

    /**
     * One axis as shown on screen. It is only formatted again when the raw position or the precision changes, so change
     * detection can compare the displayed text every frame.
     */
    private static class DisplayedCoordinate {
        private double value;
        private int decimals;
        private String text;

        private String text(double newValue, int newDecimals) {
            if (text == null || value != newValue || decimals != newDecimals) {
                value = newValue;
                decimals = newDecimals;
                text = NumberUtils.formatNumber(newValue, newDecimals);
            }
            return text;
        }
    }
}
