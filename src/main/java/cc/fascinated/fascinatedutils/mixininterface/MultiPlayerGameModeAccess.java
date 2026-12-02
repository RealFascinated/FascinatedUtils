package cc.fascinated.fascinatedutils.mixininterface;

import net.minecraft.core.BlockPos;

/**
 * Exposes the block position the game mode is currently breaking, for WAWLA's break progress.
 */
public interface MultiPlayerGameModeAccess {

    /**
     * @return the block currently being destroyed, or null when nothing is being broken
     */
    BlockPos alumite$getCurrentBreakingPos();
}
