package cc.fascinated.fascinatedutils.platform.hud.target;

import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;

import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import java.util.List;

/**
 * Probes the block or entity under the crosshair and describes it for the Wawla panel, without exposing the game's
 * block, entity or hit-result types.
 */
public interface TargetProbe {
    /**
     * Mixes the content of the target last returned by {@link #read()} or {@link #readPreview()} into the panel's
     * fingerprint. Break progress and the break bar are not part of it: the panel reads those on every frame.
     *
     * @param signature the fingerprint being built for this frame
     */
    void hashInto(HudInputSignature signature);

    /**
     * Probes the crosshair this frame. Describes the target again only when it changes, so unchanged frames reuse the
     * same text and icon.
     *
     * @return the target, or {@code null} when the crosshair is on nothing
     */
    Target read();

    /**
     * Describes the sample target shown in the HUD editor.
     *
     * @return the sample target
     */
    Target readPreview();

    /**
     * One probed target.
     *
     * @param displayName    the block's or entity's name
     * @param entityName     the entity's type name, or {@code null} for a block
     * @param sourceName     the name of the mod or game that adds the block or entity
     * @param icon           the icon drawn beside the text
     * @param breakProgress  the fraction of breaking done, from 0 to 1, for a block being broken
     * @param showBreakBar   whether the break bar is drawn
     * @param subtitleLines  extra lines describing the target, such as a crop's growth
     */
    record Target(String displayName, String entityName, String sourceName, ItemIcon icon, float breakProgress, boolean showBreakBar, List<String> subtitleLines) {
    }
}
