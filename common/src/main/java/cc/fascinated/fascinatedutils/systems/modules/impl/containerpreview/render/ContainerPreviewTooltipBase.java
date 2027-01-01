package cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The grid layout of the Container Preview tooltip, shared by every game version. Each version's tooltip extends this
 * and draws the grid's slots with its own graphics extractor, which is the only part that differs between versions.
 */
public abstract class ContainerPreviewTooltipBase implements ClientTooltipComponent {
    /** Sprite drawn behind every slot of the grid. */
    protected static final Identifier SLOT_BACKGROUND_SPRITE = Identifier.withDefaultNamespace("container/bundle/slot_background");
    /** Pixel size of one grid slot. */
    protected static final int SLOT_SIZE = 24;
    /** Number of slots in one grid row. */
    protected static final int COLUMNS = 9;

    /** The stacks the grid shows, in slot order. */
    protected final List<ItemStack> contents;

    /**
     * Creates the grid for a container's contents.
     *
     * @param contents the stacks the grid shows, in slot order
     */
    protected ContainerPreviewTooltipBase(List<ItemStack> contents) {
        this.contents = contents;
    }

    @Override
    public int getHeight(Font font) {
        return ((contents.size() + COLUMNS - 1) / COLUMNS) * SLOT_SIZE;
    }

    @Override
    public int getWidth(Font font) {
        return Math.min(COLUMNS, contents.size()) * SLOT_SIZE;
    }

    @Override
    public boolean showTooltipWithItemInHand() {
        return true;
    }
}
