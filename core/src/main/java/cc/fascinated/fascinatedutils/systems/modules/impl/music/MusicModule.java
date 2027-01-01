package cc.fascinated.fascinatedutils.systems.modules.impl.music;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.client.sound.SoundControl;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;

@Getter
public class MusicModule extends Module {

    private final ClientView clientView;
    private final SoundControl soundControl;

    private final BooleanSetting legacyMusicOnly = BooleanSetting.builder().id("legacy_music_only").defaultValue(false).build();

    private final BooleanSetting continueMusicAfterLeaving = BooleanSetting.builder().id("continue_music_after_leaving").defaultValue(false).build();

    private volatile boolean disconnectMusicRetainActive;

    public MusicModule(Translator translator, ClientView clientView, SoundControl soundControl) {
        super(translator, ModuleId.MUSIC, ModUiTextures.MUSIC, ModuleCategory.GENERAL);
        this.clientView = clientView;
        this.soundControl = soundControl;
        addSetting(legacyMusicOnly);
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
     * When {@code true}, the game's music manager should not stop the current background track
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
     * @param hasNewLevel   whether a level is being applied, {@code false} when clearing the session
     * @param vanillaStopAll runs the vanilla full sound stop
     */
    public void applyUpdateLevelEnginesSoundStop(boolean hasNewLevel, Runnable vanillaStopAll) {
        if (hasNewLevel) {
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
