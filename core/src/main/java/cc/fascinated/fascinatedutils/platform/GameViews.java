package cc.fascinated.fascinatedutils.platform;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.hud.view.BossBarView;
import cc.fascinated.fascinatedutils.platform.hud.status.EquipmentView;
import cc.fascinated.fascinatedutils.platform.hud.view.SidebarView;
import cc.fascinated.fascinatedutils.platform.hud.status.StatusEffectView;
import cc.fascinated.fascinatedutils.platform.hud.target.TargetProbe;

import java.util.List;

/**
 * Game views that only one feature reads. They travel separately from {@link Platform} so that it does not grow per feature.
 *
 * @param sidebar the scoreboard sidebar
 * @param targetProbe reads the entity or block under the crosshair
 * @param equipment the local player's equipped items
 * @param bossBars the boss bars on screen
 * @param statusEffects the local player's active status effects
 * @param particleIds the id of every particle type, for the particle filter
 * @param soundIds the id of every sound event, for the sound filter
 */
public record GameViews(
        SidebarView sidebar,
        TargetProbe targetProbe,
        EquipmentView equipment,
        BossBarView bossBars,
        StatusEffectView statusEffects,
        List<AssetId> particleIds,
        List<AssetId> soundIds) {
}
