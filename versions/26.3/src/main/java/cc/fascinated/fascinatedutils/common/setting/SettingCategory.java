package cc.fascinated.fascinatedutils.common.setting;


import cc.fascinated.fascinatedutils.platform.environment.Translator;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public record SettingCategory(String displayNameKey, List<Setting<?>> settings) {

    /**
     * @param displayNameKey Minecraft translation key (or literal) for the section header
     * @param settings       settings in this section, in display order
     */
    public SettingCategory(String displayNameKey, Setting<?>... settings) {
        this(displayNameKey, List.copyOf(Arrays.asList(settings)));
    }

    /**
     * Whether the translated section header matches a search query.
     *
     * @param translator the active translations for the UI
     * @param queryLower the lowercased query
     * @return true when the header exists and contains the query
     */
    public boolean nameMatchesSearch(Translator translator, String queryLower) {
        return displayNameKey != null && !displayNameKey.isBlank() && translator.translate(displayNameKey).toLowerCase(Locale.ROOT).contains(queryLower);
    }

}
