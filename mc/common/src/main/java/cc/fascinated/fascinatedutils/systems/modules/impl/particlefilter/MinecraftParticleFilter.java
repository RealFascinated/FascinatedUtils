package cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter;

import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Checks the particle filter toggle for a particle type the game is about to create. The registered particle types are
 * mapped to their toggles once, so each spawn costs one identity lookup and no registry search.
 */
public class MinecraftParticleFilter {

    private final ParticleFilterModule module;
    private final Map<ParticleType<?>, BooleanSetting> togglesByType = new IdentityHashMap<>();

    /**
     * Maps every registered particle type to its toggle.
     *
     * @param module the particle filter module whose toggles are read
     */
    public MinecraftParticleFilter(ParticleFilterModule module) {
        this.module = module;
        for (Identifier identifier : BuiltInRegistries.PARTICLE_TYPE.keySet()) {
            BooleanSetting toggle = module.toggleFor(MinecraftAsset.id(identifier));
            if (toggle != null) {
                togglesByType.put(BuiltInRegistries.PARTICLE_TYPE.getValue(identifier), toggle);
            }
        }
    }

    /**
     * Checks whether the particle filter module is enabled, so filtering only runs while it is on.
     *
     * @return whether the module is enabled
     */
    public boolean isEnabled() {
        return module.isEnabled();
    }

    /**
     * Checks whether the user has switched off the given particle type.
     *
     * @param particleType the particle type about to be created
     * @return true when particles of this type should be suppressed
     */
    public boolean isParticleTypeBlocked(ParticleType<?> particleType) {
        BooleanSetting toggle = togglesByType.get(particleType);
        return toggle != null && !toggle.getValue();
    }
}
