package cc.fascinated.fascinatedutils.platform.client;

/**
 * Controls client sound playback.
 */
public interface SoundControl {
    /**
     * Stops active sounds while leaving music playing.
     */
    void stopAllExceptMusic();
}
