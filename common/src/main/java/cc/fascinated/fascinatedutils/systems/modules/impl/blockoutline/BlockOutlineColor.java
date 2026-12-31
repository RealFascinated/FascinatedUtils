package cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;

import java.util.Optional;

/**
 * Resolves the colour of the block outline while the block outline module replaces it. The outline hooks of each game
 * version pass vanilla's colour through here.
 */
public class BlockOutlineColor {

    /**
     * Returns the module's outline colour when the outline is shown, or vanilla's colour otherwise.
     *
     * @param defaultColor the vanilla outline colour as an ARGB value
     * @return the ARGB colour the outline is drawn with
     */
    public int resolveColor(int defaultColor) {
        Optional<BlockOutlineModule> module = ModuleRegistry.INSTANCE.getModule(BlockOutlineModule.class);
        if (module.isPresent() && module.get().isEnabled() && module.get().getShowOutline().isEnabled()) {
            return module.get().getOutlineColor().getResolvedArgb();
        }
        return defaultColor;
    }
}
