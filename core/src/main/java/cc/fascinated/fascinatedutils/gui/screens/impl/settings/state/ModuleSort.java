package cc.fascinated.fascinatedutils.gui.screens.impl.settings.state;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ModuleSort {
    DEFAULT("alumite.setting.shell.sort_default"),
    LAST_USED("alumite.setting.shell.sort_last_used"),
    ENABLED_FIRST("alumite.setting.shell.sort_enabled_first");

    private final String translationKey;

    /**
     * Resolves the localized label for this sort.
     *
     * @return the translated display name
     */
    public String displayName(Translator translator) {
        return translator.translate(translationKey);
    }
}
