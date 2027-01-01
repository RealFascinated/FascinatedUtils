package cc.fascinated.fascinatedutils.systems.turboparticles;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import net.minecraft.client.particle.SingleQuadParticle;

/**
 * Decides which quad particles vanilla draws in a frame. The quad group mixin only hooks vanilla's frustum test and delegates
 * here, so the decision and the count are written once for every game version.
 */
public class QuadParticleExtractHooks {

    /**
     * Returns whether vanilla extracts a quad particle for drawing, and counts it when it does.
     *
     * @param inFrustum whether vanilla's frustum test passed for the particle
     * @param particle the particle vanilla is about to extract
     * @return true when the particle is extracted, false when it is outside the frustum or hidden as culled
     */
    public boolean keepsExtraction(boolean inFrustum, SingleQuadParticle particle) {
        TurboParticles turboParticles = AlumiteRuntime.INSTANCE.getTurboParticles();
        if (!inFrustum || turboParticles.isHidingCulled() && ((Cullable) particle).alumite$isCulled()) {
            return false;
        }
        if (turboParticles.isEnabled()) {
            turboParticles.getParticleCounter().markExtracted();
        }
        return true;
    }
}
