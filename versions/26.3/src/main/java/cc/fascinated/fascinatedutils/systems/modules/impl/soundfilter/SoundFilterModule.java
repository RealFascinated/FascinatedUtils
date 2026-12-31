package cc.fascinated.fascinatedutils.systems.modules.impl.soundfilter;

import cc.fascinated.fascinatedutils.platform.gui.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import lombok.Getter;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
public class SoundFilterModule extends Module {

    private final List<BooleanSetting> soundToggles = new ArrayList<>();
    private final Map<String, BooleanSetting> togglesById = new HashMap<>();

    public SoundFilterModule(Translator translator) {
        super(translator, ModuleId.SOUND_FILTER, "Sound Filter", ModuleCategory.GENERAL);
        initSoundToggles();
    }

    private void initSoundToggles() {
        for (var identifier : BuiltInRegistries.SOUND_EVENT.keySet()) {
            AssetId assetId = MinecraftAsset.id(identifier);
            String settingId = assetId.namespace() + ":" + assetId.path();
            BooleanSetting soundToggle = BooleanSetting.builder().categoryDisplayKey(assetId.namespace()).id(settingId).displayName(settingId).tooltip(() -> getTranslator().translate("alumite.module.soundfilter.toggle.description")).defaultValue(true).build();
            soundToggles.add(soundToggle);
            togglesById.put(settingId, soundToggle);
            addSetting(soundToggle);
        }
    }
}
