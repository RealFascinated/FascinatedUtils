package cc.fascinated.fascinatedutils.platform.hud.view;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;

import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import java.util.List;

/**
 * Reads the scoreboard objective shown in the sidebar without exposing the game's scoreboard types.
 */
public interface SidebarView {
    /**
     * Mixes everything {@link #read()} depends on into the panel's fingerprint, so the panel is only rebuilt when
     * the sidebar content actually changes.
     *
     * @param signature the fingerprint being built for this frame
     */
    void hashInto(HudInputSignature signature);

    /**
     * Reads the sidebar objective's title and its rows in display order. Called only when {@link #hashInto} changes.
     *
     * @return the snapshot; its title is {@code null} when no objective is shown in the sidebar
     */
    Snapshot read();

    /**
     * The sidebar at the moment it was read.
     *
     * @param title the objective's display name, or {@code null} when no objective is shown
     * @param rows  the visible entries in display order, unlimited
     */
    record Snapshot(TextLine title, List<Row> rows) {
    }

    /**
     * One sidebar entry.
     *
     * @param name  the entry's name, already formatted with its team's prefix and colour
     * @param score the entry's score, already formatted; may be empty
     */
    record Row(TextLine name, TextLine score) {
    }
}
