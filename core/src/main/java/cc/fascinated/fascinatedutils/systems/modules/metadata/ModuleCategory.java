package cc.fascinated.fascinatedutils.systems.modules.metadata;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum ModuleCategory {
    GENERAL("alumite.module.category.general"),
    HUD("alumite.module.category.hud");

    private final String translationKey;

    public String getDisplayName(Translator translator) {
        return translator.translate(translationKey);
    }
}
