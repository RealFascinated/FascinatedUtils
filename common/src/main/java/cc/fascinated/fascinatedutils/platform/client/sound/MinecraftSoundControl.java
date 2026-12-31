package cc.fascinated.fascinatedutils.platform.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;

/**
 * Stops vanilla sound sources while leaving the music source playing.
 */
public class MinecraftSoundControl implements SoundControl {

    @Override
    public void stopAllExceptMusic() {
        SoundManager soundManager = Minecraft.getInstance().getSoundManager();
        for (SoundSource soundSource : SoundSource.values()) {
            if (soundSource == SoundSource.MUSIC) {
                continue;
            }
            soundManager.stop(null, soundSource);
        }
    }
}
