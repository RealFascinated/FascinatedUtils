package cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy;

import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Requests the vibrancy post effect each frame on renderers that keep a set of requested post effects, so the effect
 * is applied only while the module is enabled.
 */
public class VibrancyPostEffectRequest {
    private final Identifier vibrancyId;

    /**
     * Creates the request for one vibrancy post effect.
     *
     * @param vibrancyId the identifier of the vibrancy post effect to request
     */
    public VibrancyPostEffectRequest(Identifier vibrancyId) {
        this.vibrancyId = vibrancyId;
    }

    /**
     * Adds the vibrancy post effect to the requested set while the module is enabled.
     *
     * @param requestedPostEffects the renderer's set of requested post effects, which the effect is added to
     */
    public void request(List<Identifier> requestedPostEffects) {
        if (ModuleRegistry.INSTANCE.getModule(VibrancyModule.class).filter(Module::isEnabled).isPresent()) {
            requestedPostEffects.add(vibrancyId);
        }
    }
}
