package cc.fascinated.fascinatedutils.systems.turboparticles;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.function.ToIntBiFunction;

/**
 * Caches the packed light of block positions for the particle light lookup. Hundreds of particles share a block, and light
 * only changes between frames, so the vanilla lookup runs once per block position per frame instead of once per particle.
 */
public class ParticleLightCache {
    // Packed light coordinates seen this frame, indexed by the packed block position. -1 marks a free slot because
    // vanilla never returns a negative light coordinate.
    private static final int CACHE_SIZE = 256;

    private final long[] lightKeys = new long[CACHE_SIZE];
    private final int[] lightValues = new int[CACHE_SIZE];
    // A single scratch position is enough: the chunk test and the light lookup read it right after it is set, and nothing keeps it.
    private final BlockPos.MutableBlockPos scratchPos = new BlockPos.MutableBlockPos();
    private WeakReference<Object> cachedLevel = new WeakReference<>(null);
    private long cachedFrame = Long.MIN_VALUE;

    /**
     * Returns the shared scratch block position that holds the block containing a particle.
     *
     * @param particleX the particle's x position
     * @param particleY the particle's y position
     * @param particleZ the particle's z position
     * @return the scratch position, valid until the next call
     */
    public BlockPos scratchPosFor(double particleX, double particleY, double particleZ) {
        return scratchPos.set(BlockPos.asLong(Mth.floor(particleX), Mth.floor(particleY), Mth.floor(particleZ)));
    }

    /**
     * Returns the packed light of a block position, resolving it through the vanilla lookup only on a cache miss.
     *
     * @param <L> the level type the vanilla lookup reads
     * @param level the level the particle is in
     * @param pos the block position to read the light of
     * @param vanillaLookup the vanilla light lookup, used on a miss
     * @return the packed light coordinates of the position
     */
    public <L> int lightCoords(L level, BlockPos pos, ToIntBiFunction<L, BlockPos> vanillaLookup) {
        long frame = Minecraft.getInstance().getFrameTimeNs();
        if (frame != cachedFrame || level != cachedLevel.get()) {
            cachedFrame = frame;
            cachedLevel = new WeakReference<>(level);
            Arrays.fill(lightValues, -1);
        }

        long key = pos.asLong();
        int slot = (int) (key ^ (key >>> 32)) & (CACHE_SIZE - 1);
        int cached = lightValues[slot];
        if (cached >= 0 && lightKeys[slot] == key) {
            return cached;
        }

        int light = vanillaLookup.applyAsInt(level, pos);
        lightKeys[slot] = key;
        lightValues[slot] = light;
        return light;
    }
}
