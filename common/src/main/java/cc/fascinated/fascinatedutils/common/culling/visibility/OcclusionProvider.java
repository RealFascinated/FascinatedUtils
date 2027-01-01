package cc.fascinated.fascinatedutils.common.culling.visibility;

import com.logisticscraft.occlusionculling.DataProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Answers the occlusion culler's block lookups from the client level. Used by one cull thread only.
 */
public class OcclusionProvider implements DataProvider {
    private final BlockPos.MutableBlockPos scratchPos = new BlockPos.MutableBlockPos();
    private ClientLevel level = null;

    // Consecutive lookups of a ray nearly always stay in one chunk, so the last one is kept for the rest of the pass.
    private LevelChunk chunk = null;
    private int chunkX;
    private int chunkZ;

    /**
     * Binds the provider to the current level for one cull pass.
     */
    public void beginPass() {
        level = Minecraft.getInstance().level;
        chunk = null;
    }

    /**
     * Drops the level and chunk so an idle cull thread does not keep an old world in memory.
     */
    public void endPass() {
        level = null;
        chunk = null;
    }

    @Override
    public boolean prepareChunk(int chunkX, int chunkZ) {
        // False would make the ray count as blocked; unloaded chunks hold air, which blocks nothing.
        return true;
    }

    @Override
    public boolean isOpaqueFullCube(int x, int y, int z) {
        if (level == null) {
            return false;
        }
        int blockChunkX = SectionPos.blockToSectionCoord(x);
        int blockChunkZ = SectionPos.blockToSectionCoord(z);
        if (chunk == null || blockChunkX != chunkX || blockChunkZ != chunkZ) {
            chunk = level.getChunk(blockChunkX, blockChunkZ);
            chunkX = blockChunkX;
            chunkZ = blockChunkZ;
        }
        return chunk.getBlockState(scratchPos.set(x, y, z)).isSolidRender();
    }
}
