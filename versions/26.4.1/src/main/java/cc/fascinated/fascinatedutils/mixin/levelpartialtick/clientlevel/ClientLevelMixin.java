package cc.fascinated.fascinatedutils.mixin.levelpartialtick.clientlevel;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.level.ClientLevelHooks;
import cc.fascinated.fascinatedutils.systems.level.VanillaCommonTickLevelHooks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
    @Unique
    private static final PerfProbe.Section ALUMITE$BLOCK_EFFECT = PerfProbe.INSTANCE.section("particlefilter.block_effect");
    @Unique
    private static final ClientLevelHooks ALUMITE$HOOKS = new VanillaCommonTickLevelHooks();

    @Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
    private void alumite$onAddDestroyBlockEffect(BlockPos pos, BlockState state, CallbackInfo ci) {
        long start = ALUMITE$BLOCK_EFFECT.begin();
        try {
            if (ALUMITE$HOOKS.cancelsBlockEffect(ParticleTypes.BLOCK_CRUMBLE)) {
                ci.cancel();
            }
        } finally {
            ALUMITE$BLOCK_EFFECT.end(start);
        }
    }

    @Inject(method = "addBreakingBlockEffects", at = @At("HEAD"), cancellable = true)
    private void alumite$onAddBreakingBlockEffects(BlockPos pos, Direction direction, boolean playSound, CallbackInfo ci) {
        long start = ALUMITE$BLOCK_EFFECT.begin();
        try {
            if (ALUMITE$HOOKS.cancelsBlockEffect(ParticleTypes.BLOCK)) {
                ci.cancel();
            }
        } finally {
            ALUMITE$BLOCK_EFFECT.end(start);
        }
    }

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void alumite$skipCulledEntityTick(Entity entity, CallbackInfo info) {
        if (ALUMITE$HOOKS.skipsEntityTick(entity)) {
            info.cancel();
        }
    }

    /**
     * Particles ticking on the async worker (drips, fireworks) play sounds, and the sound engine is main-thread only.
     */
    @Inject(method = "playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V", at = @At("HEAD"), cancellable = true)
    private void alumite$playPositionSoundOnMainThread(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay, CallbackInfo ci) {
        if (ALUMITE$HOOKS.deferPositionSound((ClientLevel) (Object) this, x, y, z, sound, source, volume, pitch, distanceDelay)) {
            ci.cancel();
        }
    }

    @Inject(method = "playLocalSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V", at = @At("HEAD"), cancellable = true)
    private void alumite$playEntitySoundOnMainThread(Entity sourceEntity, SoundEvent sound, SoundSource source, float volume, float pitch, CallbackInfo ci) {
        if (ALUMITE$HOOKS.deferEntitySound((ClientLevel) (Object) this, sourceEntity, sound, source, volume, pitch)) {
            ci.cancel();
        }
    }
}
