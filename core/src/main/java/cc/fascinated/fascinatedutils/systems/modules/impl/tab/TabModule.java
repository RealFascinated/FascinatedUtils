package cc.fascinated.fascinatedutils.systems.modules.impl.tab;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.util.NumberUtils;
import cc.fascinated.fascinatedutils.common.color.PingColors;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.AccessLevel;
import lombok.Getter;

@Getter
public class TabModule extends Module {
    private static final int PING_CACHE_SIZE = 1024;

    private final TextLine[] pingComponentCache = new TextLine[PING_CACHE_SIZE];
    private final int[] pingComponentColors = new int[PING_CACHE_SIZE];

    private final EnumSetting<PingMode> pingMode = EnumSetting.<PingMode>builder().id("ping_mode").defaultValue(PingMode.BARS).build();
    private final BooleanSetting coloredPing = BooleanSetting.builder().id("colored_ping").defaultValue(true).build();
    private final SliderSetting maxPlayerSlots = SliderSetting.builder().id("max_player_slots").defaultValue(80f).minValue(20f).maxValue(180f).step(20f).valueFormatter((slots) -> NumberUtils.formatNumber(slots, 0) + " slots").build();

    @Getter(AccessLevel.NONE)
    private final TextService textService;

    /**
     * @param translator the translator used for the tab settings
     * @param textService the service that lays out the ping labels
     */
    public TabModule(Translator translator, TextService textService) {
        super(translator, ModuleId.TAB, ModUiTextures.LAYOUT_NAVBAR, ModuleCategory.GENERAL);
        this.textService = textService;
        addSetting(pingMode);
        addSetting(coloredPing);
        addSetting(maxPlayerSlots);
    }

    /**
     * Resolves the colour of a millisecond ping label.
     *
     * @param latency the player latency in milliseconds
     * @return the ARGB colour, white when coloured ping is off
     */
    public int pingColor(int latency) {
        return coloredPing.getValue() ? PingColors.getPingColor(latency) : 0xFFFFFFFF;
    }

    /**
     * Builds the coloured "NNms" label drawn in the tab list in millisecond ping mode.
     *
     * @param latency the player latency in milliseconds
     * @return the label prepared for drawing
     */
    public TextLine millisecondsPingLine(int latency) {
        int color = pingColor(latency) & 0xFFFFFF;
        boolean cacheable = latency >= 0 && latency < PING_CACHE_SIZE;
        if (cacheable) {
            TextLine cached = pingComponentCache[latency];
            if (cached != null && pingComponentColors[latency] == color) {
                return cached;
            }
        }
        TextLine line = textService.component(Component.text(latency + "ms", TextColor.color(color)));
        if (cacheable) {
            pingComponentCache[latency] = line;
            pingComponentColors[latency] = color;
        }
        return line;
    }

    public enum PingMode {
        BARS, MILLISECONDS, NONE
    }
}
