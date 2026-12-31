package cc.fascinated.fascinatedutils.platform.gui.text;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;

/**
 * Resolves labels through the same active translations that Minecraft uses for its own UI.
 */
public class MinecraftTranslator implements Translator {
    private Language lastLanguage = Language.getInstance();
    private int generation;

    @Override
    public String translate(String key, Object... arguments) {
        return I18n.get(key, arguments);
    }

    @Override
    public boolean has(String key) {
        return Language.getInstance().has(key);
    }

    @Override
    public synchronized int generation() {
        Language activeLanguage = Language.getInstance();
        if (lastLanguage != activeLanguage) {
            lastLanguage = activeLanguage;
            generation++;
        }
        return generation;
    }

    @Override
    public String language() {
        return Minecraft.getInstance().getLanguageManager().getSelected();
    }
}
