package cc.fascinated.fascinatedutils.systems.modules.impl.soundfilter;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SoundFilterModule extends Module {

    private final Map<String, BooleanSetting> togglesById = new HashMap<>();

    /**
     * Creates the sound filter with one toggle per sound event the game registers.
     *
     * @param translator the active translations for the toggle tooltips
     * @param soundIds the id of every registered sound event
     */
    public SoundFilterModule(Translator translator, List<AssetId> soundIds) {
        super(translator, ModuleId.SOUND_FILTER, ModUiTextures.VOLUME, ModuleCategory.GENERAL);
        initSoundToggles(soundIds);
    }

    /**
     * Finds the toggle that controls one sound event.
     *
     * @param soundId the sound event's registered id, in {@code namespace:path} form
     * @return the toggle, or null when the game registers no sound event with that id
     */
    public BooleanSetting toggleFor(String soundId) {
        return togglesById.get(soundId);
    }

    private void initSoundToggles(List<AssetId> soundIds) {
        for (AssetId assetId : soundIds) {
            String settingId = assetId.namespace() + ":" + assetId.path();
            BooleanSetting soundToggle = BooleanSetting.builder().categoryDisplayKey(assetId.namespace()).id(settingId).displayName(settingId).tooltip(() -> getTranslator().translate("alumite.module.soundfilter.toggle.description")).defaultValue(true).build();
            togglesById.put(settingId, soundToggle);
            addSetting(soundToggle);
        }
    }
}
