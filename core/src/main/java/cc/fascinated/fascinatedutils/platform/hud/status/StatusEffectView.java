package cc.fascinated.fascinatedutils.platform.hud.status;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;

import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import java.util.List;

/**
 * Reads the status effects the local player has that should show an icon, without exposing the game's effect types.
 */
public interface StatusEffectView {
    /**
     * Mixes everything {@link #read()} depends on into the panel's fingerprint. Durations are hashed in whole seconds
     * so the panel is not rebuilt every tick, and the flashing state is hashed because it changes what is drawn.
     *
     * @param signature the fingerprint being built for this frame
     */
    void hashInto(HudInputSignature signature);

    /**
     * Reads the visible effects in the game's order. Called only when {@link #hashInto} changes.
     *
     * @return the effects, empty when the local player is absent or has none to show
     */
    List<Effect> read();

    /**
     * One visible status effect at the moment it was read.
     *
     * @param sprite         the icon sprite of the effect
     * @param name           the effect's display name, without its level
     * @param amplifier      the effect's level minus one; zero for the first level
     * @param ambient        whether the effect comes from a beacon or similar source and never flashes
     * @param durationTicks  the remaining duration in game ticks, or a negative value when the effect is infinite
     * @param durationText   the remaining duration formatted by the game; empty when the effect is infinite
     */
    record Effect(AssetId sprite, String name, int amplifier, boolean ambient, int durationTicks, String durationText) {
    }
}
