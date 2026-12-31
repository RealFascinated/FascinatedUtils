package cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy;

import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import net.minecraft.resources.Identifier;

/**
 * Decides what the renderer's single post-effect slot should do for vibrancy on game versions where only one post effect
 * is active at a time. The renderer hook applies the returned action, so the decision is written once for those versions.
 */
public class VibrancyPostEffectSlot {
    private final Identifier vibrancyId;

    /**
     * What the renderer hook must do to the post-effect slot this tick.
     */
    public enum Action {
        /** Leave the slot as it is. */
        LEAVE,
        /** Clear the slot, which still holds vibrancy while the module is disabled. */
        CLEAR,
        /** Keep vibrancy's effect marked active, because vanilla's F4 toggle would switch it off. */
        KEEP_ACTIVE,
        /** Take the slot for vibrancy while the module is enabled. */
        TAKE
    }

    /**
     * Creates the slot decision for one vibrancy post effect.
     *
     * @param vibrancyId the identifier of the vibrancy post effect the slot is taken with
     */
    public VibrancyPostEffectSlot(Identifier vibrancyId) {
        this.vibrancyId = vibrancyId;
    }

    /**
     * Returns the identifier of the vibrancy post effect.
     *
     * @return the identifier the slot is taken with
     */
    public Identifier identifier() {
        return vibrancyId;
    }

    /**
     * Returns what to do with the post-effect slot, given the effect it holds now.
     *
     * @param currentPostEffect the identifier of the post effect the slot holds, or null when it holds none
     * @return the action the renderer must apply to the slot
     */
    public Action nextAction(Identifier currentPostEffect) {
        boolean slotIsVibrancy = vibrancyId.equals(currentPostEffect);
        boolean vibrancyEnabled = ModuleRegistry.INSTANCE.getModule(VibrancyModule.class).filter(Module::isEnabled).isPresent();
        if (!vibrancyEnabled) {
            return slotIsVibrancy ? Action.CLEAR : Action.LEAVE;
        }
        return slotIsVibrancy ? Action.KEEP_ACTIVE : Action.TAKE;
    }
}
