package cc.fascinated.fascinatedutils.platform.hud.view;

import cc.fascinated.fascinatedutils.mixin.hudclass.scoreboard.GuiScoreDisplayOrderAccessor;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads the sidebar objective from the vanilla client's scoreboard. Scores are sorted in the game's display order. The
 * scoreboard is fingerprinted once per player tick, not every frame.
 */
public class MinecraftSidebarView implements SidebarView {

    private final HudInputSignature tickSignature = new HudInputSignature();
    private Player hashedPlayer;
    private int hashedTick;

    @Override
    public void hashInto(HudInputSignature signature) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            hashedPlayer = null;
            signature.add(false);
            return;
        }
        if (hashedPlayer != player || hashedTick != player.tickCount) {
            tickSignature.reset();
            hashScoreboard(tickSignature);
            hashedPlayer = player;
            hashedTick = player.tickCount;
        }
        signature.add(tickSignature.value());
    }

    private void hashScoreboard(HudInputSignature signature) {
        ClientLevel level = Minecraft.getInstance().level;
        Objective objective = level == null ? null : level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) {
            signature.add(false);
            return;
        }
        Scoreboard board = level.getScoreboard();
        signature.add(true).add(objective.getName()).add(objective.getDisplayName()).add(objective.numberFormat());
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
    public Snapshot read() {
        ClientLevel level = Minecraft.getInstance().level;
        Objective objective = level == null ? null : level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) {
            return new Snapshot(null, List.of());
        }
        Scoreboard board = level.getScoreboard();
        NumberFormat objectiveScoreFormat = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        List<PlayerScoreEntry> entries = new ArrayList<>();
        for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
            if (!entry.isHidden()) {
                entries.add(entry);
            }
        }
        entries.sort(GuiScoreDisplayOrderAccessor.scoreDisplayOrder());

        List<Row> rows = new ArrayList<>(entries.size());
        for (PlayerScoreEntry entry : entries) {
            TextLine name = new MinecraftTextLine(PlayerTeam.formatNameForTeam(board.getPlayersTeam(entry.owner()), entry.ownerName()));
            NumberFormat format = entry.numberFormatOverride() == null ? objectiveScoreFormat : entry.numberFormatOverride();
            rows.add(new Row(name, new MinecraftTextLine(format.format(entry.value()))));
        }
        return new Snapshot(new MinecraftTextLine(objective.getDisplayName()), rows);
    }
}
