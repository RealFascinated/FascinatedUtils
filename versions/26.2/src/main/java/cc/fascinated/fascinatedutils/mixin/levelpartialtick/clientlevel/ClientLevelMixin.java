package cc.fascinated.fascinatedutils.mixin.levelpartialtick.clientlevel;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter.MinecraftParticleFilter;
import cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter.ParticleFilterModule;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.AngerLevel;
import net.minecraft.world.entity.monster.warden.Warden;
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
    private static final int FULL_TICK_INTERVAL = 4;

    @Unique
    private MinecraftParticleFilter alumite$particleFilter;

    @Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
    private void alumite$onAddDestroyBlockEffect(BlockPos pos, BlockState state, CallbackInfo ci) {
        long start = ALUMITE$BLOCK_EFFECT.begin();
        try {
            alumite$cancelIfParticleDisabled(ParticleTypes.BLOCK_CRUMBLE, ci);
        } finally {
            ALUMITE$BLOCK_EFFECT.end(start);
        }
    }

    @Inject(method = "addBreakingBlockEffect", at = @At("HEAD"), cancellable = true)
    private void alumite$onAddBreakingBlockEffect(BlockPos pos, Direction direction, CallbackInfo ci) {
        long start = ALUMITE$BLOCK_EFFECT.begin();
        try {
            alumite$cancelIfParticleDisabled(ParticleTypes.BLOCK, ci);
        } finally {
            ALUMITE$BLOCK_EFFECT.end(start);
        }
    }

    @Unique
    private void alumite$cancelIfParticleDisabled(ParticleType<?> particleType, CallbackInfo ci) {
        if (alumite$particleFilter == null) {
            alumite$particleFilter = ModuleRegistry.INSTANCE.getModule(ParticleFilterModule.class).map(MinecraftParticleFilter::new).orElse(null);
        }
        if (alumite$particleFilter == null || !alumite$particleFilter.isEnabled()) {
            return;
        }
        if (alumite$particleFilter.isParticleTypeBlocked(particleType)) {
            ci.cancel();
        }
    }

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void alumite$skipCulledEntityTick(Entity entity, CallbackInfo info) {
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled()) {
            return;
        }

        EntitiesCullTask cullTask = AlumiteRuntime.INSTANCE.getTurboEntities().getCullTask();
        if (cullTask == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Frustum viewFrustum = AlumiteRuntime.INSTANCE.getTurboEntities().getViewFrustum();
        boolean culled = entity instanceof Cullable cullable && cullable.alumite$isCulled()
                || viewFrustum != null && !viewFrustum.isVisible(entity.getBoundingBox().inflate(1.0));
        if (entity == minecraft.player || entity == minecraft.getCameraEntity() || entity.isVehicle() || entity.isPassenger() || !culled) {
            AlumiteRuntime.INSTANCE.getTurboEntities().incrementTickedEntities();
            return;
        }

        // Only living entities get the minimal tick: anything else (projectiles, items, vehicles) must keep simulating
        // or it jumps when revealed. Living entities still take a full tick now and then so head turn, swim and elytra
        // animation state catch up instead of snapping. The interval is offset by entity id so entities that spawned
        // together don't all take their full tick on the same game tick.
        if (!(entity instanceof LivingEntity) || (entity.tickCount + entity.getId()) % FULL_TICK_INTERVAL == 0) {
            AlumiteRuntime.INSTANCE.getTurboEntities().incrementTickedEntities();
            return;
        }

        // Entity is culled — run a minimal tick to keep interpolation and hurt flash correct.
        // 26.2 has no Entity.commonTick(), so this mirrors its body: invulnerability countdown, old pos/rot
        // snapshot, interpolation step and the tick counter.
        if (entity.invulnerableTime > 0) {
            entity.invulnerableTime--;
        }
        entity.setOldPosAndRot();
        InterpolationHandler interpolation = entity.getInterpolation();
        if (interpolation != null) {
            interpolation.interpolate();
        }
        entity.tickCount++;
        if (entity instanceof LivingEntity living) {
            living.aiStep();
            if (living.hurtTime > 0) {
                living.hurtTime--;
            }
        }
        // the warden sounds are generated clientside instead of serverside, so simulate
        // that part of the code here.
        if (entity instanceof Warden warden) {
            if (minecraft.level.isClientSide() && !warden.isSilent() && warden.tickCount % getWardenHeartBeatDelay(warden) == 0) {
                minecraft.level.playLocalSound(warden.getX(), warden.getY(), warden.getZ(), SoundEvents.WARDEN_HEARTBEAT, warden.getSoundSource(), 5.0F, warden.getVoicePitch(), false);
            }
        }
        AlumiteRuntime.INSTANCE.getTurboEntities().incrementSkippedEntityTicks();
        info.cancel();
    }

    /**
     * Copy of that method, since it's private. No need to use an access widener for
     * this
     */
    @Unique
    private int getWardenHeartBeatDelay(Warden warden) {
        float f = (float) warden.getClientAngerLevel() / AngerLevel.ANGRY.getMinimumAnger();
        return 40 - Mth.floor(Math.clamp(f, 0.0F, 1.0F) * 30.0F);
    }

    /**
     * Particles ticking on the async worker (drips, fireworks) play sounds, and the sound engine is main-thread only.
     */
    @Inject(method = "playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V", at = @At("HEAD"), cancellable = true)
    private void alumite$playPositionSoundOnMainThread(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isSameThread()) {
            return;
        }
        ci.cancel();
        ClientLevel level = (ClientLevel) (Object) this;
        minecraft.execute(() -> level.playLocalSound(x, y, z, sound, source, volume, pitch, distanceDelay));
    }

    @Inject(method = "playLocalSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V", at = @At("HEAD"), cancellable = true)
    private void alumite$playEntitySoundOnMainThread(Entity sourceEntity, SoundEvent sound, SoundSource source, float volume, float pitch, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isSameThread()) {
            return;
        }
        ci.cancel();
        ClientLevel level = (ClientLevel) (Object) this;
        minecraft.execute(() -> level.playLocalSound(sourceEntity, sound, source, volume, pitch));
    }
}
