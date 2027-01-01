package cc.fascinated.fascinatedutils.mixin.common.minecraft;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.music.MusicModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.music.feature.LegacyMusicFeature;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Unique
    private static final PerfProbe.Section ALUMITE$TICK_FULL = PerfProbe.INSTANCE.section("tick.full");
    @Unique
    private long alumite$tickStart;
    @Unique
    private long alumite$tickAllocStart;

    @Unique
    private LegacyMusicFeature alumite$legacyMusic;

    @Unique
    private LegacyMusicFeature alumite$legacyMusicFeature(MusicModule module) {
        if (alumite$legacyMusic == null) {
            alumite$legacyMusic = new LegacyMusicFeature(module);
        }
        return alumite$legacyMusic;
    }

    @WrapOperation(method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;stop()V"))
    private void alumite$continueMusicAcrossLevelEngineTeardown(SoundManager soundManager, Operation<Void> original, ClientLevel newLevel, boolean stopSounds) {
        ModuleRegistry.INSTANCE.getModule(MusicModule.class).ifPresentOrElse(module -> module.applyUpdateLevelEnginesSoundStop(newLevel != null, () -> original.call(soundManager)), () -> original.call(soundManager));
    }

    @Inject(method = "getSituationalMusic", at = @At("RETURN"), cancellable = true)
    private void alumite$legacyMusicChannels(CallbackInfoReturnable<Music> cir) {
        ModuleRegistry.INSTANCE.getModule(MusicModule.class).ifPresent(module -> {
            LegacyMusicFeature legacyMusic = alumite$legacyMusicFeature(module);
            if (!legacyMusic.isFilterActive()) {
                return;
            }
            Music music = cir.getReturnValue();
            if (music == null) {
                return;
            }
            if (legacyMusic.isVanillaGlobalMusicChannel(music.sound())) {
                return;
            }
            cir.setReturnValue(Musics.GAME);
        });
    }

    /**
     * Times the real vanilla client tick, which includes every tick mixin the mod adds.
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void alumite$tickBegin(CallbackInfo callbackInfo) {
        alumite$tickStart = PerfProbe.INSTANCE.begin();
        alumite$tickAllocStart = PerfProbe.INSTANCE.beginAllocation();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void alumite$tickEnd(CallbackInfo callbackInfo) {
        ALUMITE$TICK_FULL.end(alumite$tickStart);
        ALUMITE$TICK_FULL.endAllocation(alumite$tickAllocStart);
    }
}
