package cc.fascinated.fascinatedutils.debug.perf.tests.particle;

import cc.fascinated.fascinatedutils.debug.perf.core.registry.PerfTest;
import cc.fascinated.fascinatedutils.debug.perf.coverage.PerfCoverage;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter.MinecraftParticleFilter;
import cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter.ParticleFilterModule;
import net.minecraft.core.particles.ParticleTypes;

import java.util.List;

/**
 * Runs the real particle filter check that executes for every particle the game creates.
 */
public class ParticleFilterPerfTest extends PerfTest {
    private MinecraftParticleFilter particleFilter;
    private boolean lastResult;

    public ParticleFilterPerfTest() {
        super("particlefilter.is_blocked", "MinecraftParticleFilter.isParticleTypeBlocked for a late-registered particle type", 50, 20_000);
    }

    @Override
    public void setup() {
        particleFilter = ModuleRegistry.INSTANCE.getModule(ParticleFilterModule.class).map(MinecraftParticleFilter::new).orElseThrow();
    }

    @Override
    public List<String> covers() {
        return List.of(PerfCoverage.module(ModuleId.PARTICLE_FILTER));
    }

    @Override
    public void runOnce() {
        lastResult = particleFilter.isParticleTypeBlocked(ParticleTypes.WHITE_SMOKE);
    }
}
