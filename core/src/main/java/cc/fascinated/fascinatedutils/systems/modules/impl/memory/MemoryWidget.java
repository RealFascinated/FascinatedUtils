package cc.fascinated.fascinatedutils.systems.modules.impl.memory;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.memory.hud.MemoryHudPanel;
import lombok.AllArgsConstructor;
import lombok.Getter;

public class MemoryWidget extends HudHostModule {

    private final EnumSetting<Format> memoryFormat = EnumSetting.<Format>builder().id("memory_format").defaultValue(Format.FULL).valueFormatter(format -> getTranslator().translate(format.getTranslationKey())).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();


    public MemoryWidget(Translator translator, TextService textService) {
        super(translator, textService, ModuleId.MEMORY_WIDGET, ModUiTextures.DATABASE, HudDefaults.builder().build());
        addAppearanceSettings(true);
        addSetting(memoryFormat);
        registerHudPanel(new MemoryHudPanel(this, textService));
    }

    public EnumSetting<Format> memoryFormatSetting() {
        return memoryFormat;
    }

    @Getter
    @AllArgsConstructor
    public enum Format {
        FULL("alumite.module.memorywidget.memory_format.full"), PERCENT("alumite.module.memorywidget.memory_format.percent");

        private final String translationKey;
    }
}
