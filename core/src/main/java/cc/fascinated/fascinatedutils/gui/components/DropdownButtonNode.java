package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.control.DropdownMenuNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;

import java.util.List;
import java.util.function.ToIntFunction;

/**
 * The button of a dropdown setting: the current value and a caret that flips while the list is open. It is as wide as
 * its widest option needs in the list, so it keeps its width when the value changes and the list lines up with both of
 * its edges. In a row too narrow for that it takes the width left over and cuts a long value with an ellipsis.
 *
 * @param <T> the enum type of the setting
 */
public class DropdownButtonNode<T extends Enum<T>> extends ButtonNode {

    private static final int MINIMUM_WIDTH = 72;

    private final List<String> optionLabels;
    private final ToIntFunction<AlumiteGuiRenderer> besideWidth;

    /**
     * Creates the button.
     *
     * @param setting     the setting whose value is shown and chosen
     * @param dropdown    opens the list and knows whether it is open
     * @param save        persists the owning module or registry after the value changed
     * @param besideWidth measures what the rest of the row takes, gaps included
     */
    public DropdownButtonNode(EnumSetting<T> setting, DropdownController dropdown, Runnable save, ToIntFunction<AlumiteGuiRenderer> besideWidth) {
        super(setting::formatValueForDisplay);
        this.besideWidth = besideWidth;
        optionLabels = setting.getConstants().stream().map(setting::formatValueForDisplay).toList();
        boolean open = dropdown.isOpenFor(setting);
        setRightIcon((open ? ModUiTextures.CHEVRON_UP : ModUiTextures.CHEVRON_DOWN).texture());
        setActive(open);
        setOnPress(() -> dropdown.open(setting, this, save));
    }

    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        int availableWidth = Math.max(MINIMUM_WIDTH, parentWidth - besideWidth.applyAsInt(renderFrame));
        return Math.min(DropdownMenuNode.widthFor(renderFrame, optionLabels), availableWidth);
    }
}
