package cc.fascinated.fascinatedutils.mixininterface;

import net.minecraft.core.BlockPos;

/**
 * Exposes the block position the game mode is currently breaking, for WAWLA's break progress.
 */
public interface MultiPlayerGameModeAccess {

    /**
     * @return the block being destroyed, or a BlockPos of (-1, -1, -1) when nothing is being broken
     */
    BlockPos alumite$getCurrentBreakingPos();
}
