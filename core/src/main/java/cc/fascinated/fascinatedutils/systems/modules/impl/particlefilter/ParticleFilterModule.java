package cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
public class ParticleFilterModule extends Module {

    private final List<BooleanSetting> particleToggles = new ArrayList<>();
    private final Map<AssetId, BooleanSetting> togglesById = new HashMap<>();

    /**
     * Creates the particle filter with one toggle per particle type the game registers.
     *
     * @param translator the active translations for the toggle tooltips
     * @param particleIds the id of every registered particle type
     */
    public ParticleFilterModule(Translator translator, List<AssetId> particleIds) {
        super(translator, ModuleId.PARTICLE_FILTER, "Particle Filter", ModuleCategory.GENERAL);
        initParticleToggles(particleIds);
    }

    /**
     * Finds the toggle that controls one particle type.
     *
     * @param particleId the particle type's registered id
     * @return the toggle, or null when the game registers no particle type with that id
     */
    public BooleanSetting toggleFor(AssetId particleId) {
        return togglesById.get(particleId);
    }

    private void initParticleToggles(List<AssetId> particleIds) {
        for (AssetId assetId : particleIds) {
            String settingId = assetId.namespace() + ":" + assetId.path();
            BooleanSetting particleToggle = BooleanSetting.builder().categoryDisplayKey(assetId.namespace()).id(settingId).displayName(settingId).tooltip(() -> getTranslator().translate("alumite.module.particlefilter.toggle.description")).defaultValue(true).build();
            particleToggles.add(particleToggle);
            togglesById.put(assetId, particleToggle);
            addSetting(particleToggle);
        }
    }
}
