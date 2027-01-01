package cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout;

import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;

/**
 * Value label shown beside a slider. It is as wide as the widest value the slider can display, so its box never
 * resizes while the slider is dragged and the row gap beside the slider always holds.
 */
public class SliderValueNode extends TextNode {

    private static final TextSize VALUE_TEXT_SIZE = TextSize.COMPACT;

    private final SliderSetting setting;
    private int widestWidth = -1;

    /**
     * Creates the value label for a slider row.
     *
     * @param setting the slider whose current value is shown
     */
    public SliderValueNode(SliderSetting setting) {
        super(setting::formatValueForDisplay);
        this.setting = setting;
        setTextSize(VALUE_TEXT_SIZE);
    }

    /**
     * Measures every displayable value once and reuses the widest, since the slider's range and formatter never change.
     */
    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        if (widestWidth < 0) {
            widestWidth = setting.possibleValues().stream()
                    .mapToInt(value -> renderFrame.measureTextWidth(setting.formatValueForDisplay(value), false, VALUE_TEXT_SIZE))
                    .max()
                    .orElse(0);
        }
        return widestWidth;
    }
}
