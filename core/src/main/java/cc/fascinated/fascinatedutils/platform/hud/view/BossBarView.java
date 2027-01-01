package cc.fascinated.fascinatedutils.platform.hud.view;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;

import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import java.util.List;

/**
 * Reads the boss bars the game is currently showing without exposing the game's boss event types.
 */
public interface BossBarView {
    /**
     * Height of one line of text in the game's font, used to space the bars as the game stacks them.
     *
     * @return the line height in HUD pixels
     */
    int lineHeight();

    /**
     * Mixes everything {@link #read()} depends on into the panel's fingerprint. Bar progress is part of it, because
     * a progress change alters the drawn bar.
     *
     * @param signature the fingerprint being built for this frame
     */
    void hashInto(HudInputSignature signature);

    /**
     * Reads every boss bar in the order the game lists them. Called only when {@link #hashInto} changes.
     *
     * @return the bars, possibly empty
     */
    List<Bar> read();

    /**
     * One boss bar at the moment it was read.
     *
     * @param name         the bar's name
     * @param progress     the fraction of the bar filled, from 0 to 1
     * @param colorOrdinal the bar colour's position in the game's colour list
     * @param overlayOrdinal the bar's notch style's position in the game's overlay list
     */
    record Bar(TextLine name, double progress, int colorOrdinal, int overlayOrdinal) {
    }
}
