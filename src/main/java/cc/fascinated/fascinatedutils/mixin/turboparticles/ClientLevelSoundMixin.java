package cc.fascinated.fascinatedutils.mixin.turboparticles;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Particles ticking on the async worker (drips, fireworks) play sounds, and the sound engine is main-thread only.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSoundMixin {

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
