package cc.fascinated.fascinatedutils.systems.level;

import cc.fascinated.fascinatedutils.systems.turboparticles.ParticleFilterHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Client level behaviour shared by every version: the particle filter on block effects and the
 * main-thread hand-off of sounds. The level mixins only hook the vanilla methods and delegate here.
 */
public class ClientLevelHooks {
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
}
