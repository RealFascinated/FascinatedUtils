package cc.fascinated.fascinatedutils.systems.modules.impl.scoreboard.hud;

import cc.fascinated.fascinatedutils.platform.gui.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.AdventureText;
import net.kyori.adventure.text.Component;
import cc.fascinated.fascinatedutils.gui.core.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.RichTextNode;
import cc.fascinated.fascinatedutils.gui.node.layout.ColumnNode;
import cc.fascinated.fascinatedutils.gui.node.layout.SplitRowNode;
import cc.fascinated.fascinatedutils.mixin.scoreboard.GuiScoreDisplayOrderAccessor;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudComposeContext;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudInputSignature;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.scoreboard.ScoreboardModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ScoreboardHudPanel extends HudPanel {

    private static final TextLine VALUE_SEPARATOR = AdventureText.line(Component.text(": "));
    private static final int MAX_ROWS = 15;
    private static final int PREVIEW_PLAYER_COUNT = 4;

    private final ScoreboardModule scoreboardModule;

    public ScoreboardHudPanel(ScoreboardModule scoreboardModule) {
        super(scoreboardModule, "scoreboard", 0f);
        this.scoreboardModule = scoreboardModule;
    }

    @Override
    protected void hashInputs(HudInputSignature signature) {
        ClientLevel level = Minecraft.getInstance().level;
        Objective objective = level == null ? null : level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) {
            signature.add(false);
            return;
        }
        Scoreboard board = level.getScoreboard();
        signature.add(true).add(scoreboardModule.scoreboardHideScoreLines()).add(objective.getName()).add(objective.getDisplayName()).add(objective.numberFormat());
        // Entries are combined without regard to order: the display order is a function of the entries themselves.
        long entriesHash = 0L;
        for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
            if (entry.isHidden()) {
                continue;
            }
            PlayerTeam team = board.getPlayersTeam(entry.owner());
            long entryHash = entry.owner().hashCode();
            entryHash = entryHash * 31L + entry.ownerName().hashCode();
            entryHash = entryHash * 31L + entry.value();
            entryHash = entryHash * 31L + System.identityHashCode(entry.numberFormatOverride());
            if (team != null) {
                entryHash = entryHash * 31L + team.getName().hashCode();
                entryHash = entryHash * 31L + team.getPlayerPrefix().hashCode();
                entryHash = entryHash * 31L + team.getPlayerSuffix().hashCode();
                entryHash = entryHash * 31L + team.getColor().hashCode();
            }
            entriesHash += entryHash * 0x9E3779B97F4A7C15L;
        }
        signature.add(entriesHash);
    }

    @Override
    protected @Nullable UiNode compose(HudComposeContext context) {
        ClientLevel level = Minecraft.getInstance().level;
        Objective objective = level == null ? null : level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) {
            return context.editorMode() ? previewColumn(context) : null;
        }
        return sidebarColumn(context, level.getScoreboard(), objective);
    }

    /**
     * Builds the sidebar in display order: the centered title, then at most {@link #MAX_ROWS} rows with the name on the
     * left and the score on the right edge.
     */
    private ColumnNode sidebarColumn(HudComposeContext context, Scoreboard board, Objective objective) {
        boolean hideScores = scoreboardModule.scoreboardHideScoreLines();
        NumberFormat objectiveScoreFormat = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        List<PlayerScoreEntry> entries = new ArrayList<>();
        for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
            if (!entry.isHidden()) {
                entries.add(entry);
            }
        }
        entries.sort(GuiScoreDisplayOrderAccessor.scoreDisplayOrder());

        ColumnNode column = titledColumn(context, new MinecraftTextLine(objective.getDisplayName()));
        int separatorWidth = VALUE_SEPARATOR.width();
        int count = Math.min(entries.size(), MAX_ROWS);
        for (int index = 0; index < count; index++) {
            PlayerScoreEntry entry = entries.get(index);
            RichTextNode name = RichTextNode.line(new MinecraftTextLine(PlayerTeam.formatNameForTeam(board.getPlayersTeam(entry.owner()), entry.ownerName())), context.textShadow());
            RichTextNode score = null;
            if (!hideScores) {
                NumberFormat format = entry.numberFormatOverride() == null ? objectiveScoreFormat : entry.numberFormatOverride();
                TextLine scoreText = new MinecraftTextLine(format.format(entry.value()));
                if (scoreText.width() > 0) {
                    score = RichTextNode.line(scoreText, context.textShadow());
                }
            }
            column.addChild(new SplitRowNode(name, score, separatorWidth));
        }
        return column;
    }

    private ColumnNode previewColumn(HudComposeContext context) {
        ColumnNode column = titledColumn(context, AdventureText.line(Component.text(hudText("preview_title"))));
        for (int playerNumber = 1; playerNumber <= PREVIEW_PLAYER_COUNT; playerNumber++) {
            column.addChild(RichTextNode.component(Component.text(hudText("preview_player_" + playerNumber)), context.textShadow()));
        }
        return column;
    }

    private static ColumnNode titledColumn(HudComposeContext context, TextLine title) {
        ColumnNode column = new ColumnNode(0);
        column.addChild(RichTextNode.line(title, context.textShadow()).alignX(0.5f));
        return column;
    }
}
