package cc.fascinated.fascinatedutils.gui.screens.impl.settings.state;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Comparator;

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

    /**
     * The order this sort lists modules in; ties fall back to the display name.
     *
     * @return the module comparator
     */
    public Comparator<Module> comparator() {
        Comparator<Module> byName = Comparator.comparing(Module::getDisplayName, String.CASE_INSENSITIVE_ORDER);
        return switch (this) {
            case DEFAULT -> byName;
            case LAST_USED -> Comparator.comparingLong(Module::getLastUsedMillis).reversed().thenComparing(byName);
            case ENABLED_FIRST -> Comparator.comparing((Module module) -> !module.isEnabled()).thenComparing(byName);
        };
    }
}
