package cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The Container Preview tooltip on this game version: the shared grid layout, with each slot drawn through the
 * version's graphics.
 */
public class ClientContainerPreviewTooltip extends ContainerPreviewTooltipBase {

    /**
     * Creates the tooltip for a container's contents.
     *
     * @param contents the stacks the grid shows, in slot order
     */
    public ClientContainerPreviewTooltip(List<ItemStack> contents) {
        super(contents);
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        for (int index = 0; index < contents.size(); index++) {
            int slotX = x + (index % COLUMNS) * SLOT_SIZE;
            int slotY = y + (index / COLUMNS) * SLOT_SIZE;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_BACKGROUND_SPRITE, slotX, slotY, SLOT_SIZE, SLOT_SIZE);
            ItemStack content = contents.get(index);
            if (!content.isEmpty()) {
                graphics.item(content, slotX + 4, slotY + 4);
                graphics.itemDecorations(font, content, slotX + 4, slotY + 4);
            }
        }
    }
}
