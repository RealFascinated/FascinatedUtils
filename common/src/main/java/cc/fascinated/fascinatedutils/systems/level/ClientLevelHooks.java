package cc.fascinated.fascinatedutils.systems.level;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import cc.fascinated.fascinatedutils.systems.turboparticles.ParticleFilterHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.AngerLevel;
import net.minecraft.world.entity.monster.warden.Warden;

/**
 * Client level behaviour shared by every version: the particle filter on block effects, the minimal tick of culled
 * entities and the main-thread hand-off of sounds. The level mixins only hook the vanilla methods and delegate here.
 */
public abstract class ClientLevelHooks {
    private static final int FULL_TICK_INTERVAL = 4;

    private final ParticleFilterHooks particleFilterHooks = new ParticleFilterHooks();

    /**
     * Returns whether the particle filter blocks a particle type that the level is about to spawn as a block effect.
     *
     * @param particleType the block effect particle type
     * @return true when the effect must be cancelled
     */
    public boolean cancelsBlockEffect(ParticleType<?> particleType) {
        return particleFilterHooks.blocksParticleType(particleType);
    }

    /**
     * Decides whether a culled entity skips its full tick. A culled entity gets a minimal tick instead, and living
     * entities still take a full tick now and then so head turn, swim and elytra state catch up.
     *
     * @param entity the entity the level is about to tick
     * @return true when the full tick must be cancelled because the minimal tick ran instead
     */
    public boolean skipsEntityTick(Entity entity) {
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled()) {
            return false;
        }

        EntitiesCullTask cullTask = AlumiteRuntime.INSTANCE.getTurboEntities().getCullTask();
        if (cullTask == null) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Frustum viewFrustum = AlumiteRuntime.INSTANCE.getTurboEntities().getViewFrustum();
        boolean culled = entity instanceof Cullable cullable && cullable.alumite$isCulled()
                || viewFrustum != null && !viewFrustum.isVisible(entity.getBoundingBox().inflate(1.0));
        if (entity == minecraft.player || entity == minecraft.getCameraEntity() || entity.isVehicle() || entity.isPassenger() || !culled) {
            AlumiteRuntime.INSTANCE.getTurboEntities().incrementTickedEntities();
            return false;
        }

        // Only living entities get the minimal tick: anything else (projectiles, items, vehicles) must keep simulating
        // or it jumps when revealed. The interval is offset by entity id so entities that spawned together don't all take
        // their full tick on the same game tick.
        if (!(entity instanceof LivingEntity) || (entity.tickCount + entity.getId()) % FULL_TICK_INTERVAL == 0) {
            AlumiteRuntime.INSTANCE.getTurboEntities().incrementTickedEntities();
            return false;
        }

        // Entity is culled — run a minimal tick to keep interpolation and hurt flash correct
        commonTick(entity);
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
        return true;
    }

    /**
     * Runs the vanilla common tick of a culled entity. Each version supplies it because {@code Entity.commonTick()} only
     * exists on some versions, and this common source is compiled for all of them.
     *
     * @param entity the culled entity to tick
     */
    protected abstract void commonTick(Entity entity);

    /**
     * Hands a positional sound to the main thread when the level is called from the particle tick worker, since the sound
     * engine is main-thread only.
     *
     * @param level the level the sound plays in
     * @param x the sound's x position
     * @param y the sound's y position
     * @param z the sound's z position
     * @param sound the sound event
     * @param source the sound source category
     * @param volume the sound volume
     * @param pitch the sound pitch
     * @param distanceDelay whether the sound is delayed by its distance
     * @return true when the sound was handed to the main thread and the caller must not play it now
     */
    public boolean deferPositionSound(ClientLevel level, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay) {
        return deferToMainThread(() -> level.playLocalSound(x, y, z, sound, source, volume, pitch, distanceDelay));
    }

    /**
     * Hands an entity-sourced sound to the main thread when the level is called from the particle tick worker.
     *
     * @param level the level the sound plays in
     * @param sourceEntity the entity the sound comes from
     * @param sound the sound event
     * @param source the sound source category
     * @param volume the sound volume
     * @param pitch the sound pitch
     * @return true when the sound was handed to the main thread and the caller must not play it now
     */
    public boolean deferEntitySound(ClientLevel level, Entity sourceEntity, SoundEvent sound, SoundSource source, float volume, float pitch) {
        return deferToMainThread(() -> level.playLocalSound(sourceEntity, sound, source, volume, pitch));
    }

    /**
     * Queues a task on the main thread when the caller is not already on it.
     *
     * @param task the work to run on the main thread
     * @return true when the task was queued and the caller must not run it now
     */
    private boolean deferToMainThread(Runnable task) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isSameThread()) {
            return false;
        }
        minecraft.execute(task);
        return true;
    }

    /**
     * Returns the ticks between warden heartbeats for its current anger, copied from vanilla since that method is private.
     *
     * @param warden the warden whose heartbeat is simulated
     * @return the heartbeat delay in ticks
     */
    private int getWardenHeartBeatDelay(Warden warden) {
        float angerFraction = (float) warden.getClientAngerLevel() / AngerLevel.ANGRY.getMinimumAnger();
        return 40 - Mth.floor(Math.clamp(angerFraction, 0.0F, 1.0F) * 30.0F);
    }
}
