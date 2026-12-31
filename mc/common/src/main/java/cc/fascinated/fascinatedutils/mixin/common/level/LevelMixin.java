package cc.fascinated.fascinatedutils.mixin.common.level;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Level.class)
public class LevelMixin {
    @Shadow
    @Final
    @Mutable
    protected RandomSource random;

    @Shadow
    @Final
    private boolean isClientSide;

    // The client level's random is used by the render thread and the async particle tick, so it must be thread-safe.
    @Inject(method = "<init>", at = @At("TAIL"))
    private void alumite$useThreadSafeRandomOnClient(CallbackInfo ci) {
        if (!isClientSide) {
            return;
        }
        random = RandomSource.createThreadSafe();
    }
}
