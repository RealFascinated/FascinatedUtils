package cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab;

import cc.fascinated.fascinatedutils.gui.components.content.ListRow;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import java.util.function.BooleanSupplier;

/**
 * One module row of the module grid. A left click anywhere on the row opens the module, and the row highlights as a
 * single surface while the pointer is over any part of it except the excluded control, which keeps its own hover.
 */
public class ModuleRowNode extends ListRow {

    private final Runnable onOpen;
    private final BooleanSupplier excludedHover;

    /**
     * Creates a module row.
     *
     * @param onOpen runs when the row is clicked outside its controls
     * @param excludedHover reports whether the pointer is over a control that should keep its own hover
     */
    public ModuleRowNode(Runnable onOpen, BooleanSupplier excludedHover) {
        this.onOpen = onOpen;
        this.excludedHover = excludedHover;
        setFillResolver(theme -> isRowHighlighted() ? theme.buttonFillHover() : theme.buttonFill());
    }

    @Override
    public boolean hitTarget() {
        return true;
    }

    @Override
    public boolean onClick(float pointerX, float pointerY, PointerButton button) {
        if (button != PointerButton.LEFT) {
            return false;
        }
        onOpen.run();
        return true;
    }

    /**
     * Whether the row should show its highlight: the pointer is somewhere on the row, not on the excluded control.
     *
     * @return true when the whole row should be highlighted
     */
    private boolean isRowHighlighted() {
        return isHovered() && !excludedHover.getAsBoolean();
    }
}
