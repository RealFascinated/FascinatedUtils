package cc.fascinated.fascinatedutils.common.culling.visibility;

import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;

/**
 * Tells whether Iris is rendering its shadow map. That pass looks from the sun, so flags computed from the player's
 * camera must not hide anything in it: a mob behind a wall still casts a shadow the player can see.
 */
public class ShadowPass {
    private final boolean irisLoaded = FabricLoader.getInstance().isModLoaded("iris");

    /**
     * Checks whether the shadow map is being rendered right now.
     *
     * @return true during the Iris shadow pass, always false without Iris
     */
    public boolean isActive() {
        return irisLoaded && IrisApi.getInstance().isRenderingShadowPass();
    }
}
