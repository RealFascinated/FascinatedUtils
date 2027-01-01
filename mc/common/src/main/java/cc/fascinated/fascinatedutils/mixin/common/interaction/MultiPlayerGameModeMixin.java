package cc.fascinated.fascinatedutils.mixin.common.interaction;

import cc.fascinated.fascinatedutils.mixininterface.MultiPlayerGameModeAccess;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin implements MultiPlayerGameModeAccess {
    @Shadow
    private BlockPos destroyBlockPos;

    @Override
    public BlockPos alumite$getCurrentBreakingPos() {
        return destroyBlockPos;
    }
}
