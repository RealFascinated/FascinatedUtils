package cc.fascinated.fascinatedutils.systems.modules.impl.music;

import cc.fascinated.fascinatedutils.platform.client.ClientView;
import cc.fascinated.fascinatedutils.platform.client.SoundControl;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.music.feature.LegacyMusicFeature;
import lombok.Getter;
import net.minecraft.client.multiplayer.ClientLevel;

@Getter
public class MusicModule extends Module {

    private final ClientView clientView;
    private final SoundControl soundControl;

    private final LegacyMusicFeature legacyMusicFeature;

    private final BooleanSetting continueMusicAfterLeaving = BooleanSetting.builder().id("continue_music_after_leaving").defaultValue(false).build();

    private volatile boolean disconnectMusicRetainActive;

    public MusicModule(Translator translator, ClientView clientView, SoundControl soundControl) {
        super(translator, ModuleId.MUSIC, "Music", ModuleCategory.GENERAL);
        this.clientView = clientView;
        this.soundControl = soundControl;
        legacyMusicFeature = new LegacyMusicFeature(this);
        addSetting(continueMusicAfterLeaving);
    }

    /**
     * Whether background music should keep playing when leaving a world or disconnecting from a server.
     *
     * @return {@code true} when this module and the continue-after-leaving setting are both enabled
     */
    public boolean shouldContinueMusicAfterLeavingSession() {
        return isEnabled() && continueMusicAfterLeaving.isEnabled();
    }

    /**
     * When {@code true}, {@link net.minecraft.client.sounds.MusicManager} should not stop the current background track
     * for situational changes while on the main menu after a teardown with retain mode active.
     *
     * @return {@code true} when there is no loaded level, retain mode is on, and the setting is active
     */
    public boolean shouldSuppressStoppingCurrentMusicTrack() {
        return !clientView.inWorld() && disconnectMusicRetainActive && shouldContinueMusicAfterLeavingSession();
    }

    public void activateDisconnectMusicRetain() {
        disconnectMusicRetainActive = true;
    }

    public void clearDisconnectMusicRetain() {
        disconnectMusicRetainActive = false;
    }

    /**
     * Handles the level-engine sound teardown: either the vanilla full sound stop or
     * non-music-only stops when continuing background music across leaving or re-joining after retain.
     *
     * @param newLevel       level being applied, or {@code null} when clearing the session
     * @param vanillaStopAll runs the vanilla full sound stop
     */
    public void applyUpdateLevelEnginesSoundStop(ClientLevel newLevel, Runnable vanillaStopAll) {
        if (newLevel != null) {
            boolean wasRetaining = disconnectMusicRetainActive;
            clearDisconnectMusicRetain();
            if (wasRetaining && shouldContinueMusicAfterLeavingSession()) {
                soundControl.stopAllExceptMusic();
            }
            else {
                vanillaStopAll.run();
            }
            return;
        }
        if (!shouldContinueMusicAfterLeavingSession()) {
            clearDisconnectMusicRetain();
            vanillaStopAll.run();
            return;
        }
        activateDisconnectMusicRetain();
        soundControl.stopAllExceptMusic();
    }
}
