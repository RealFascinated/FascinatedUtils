package cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render;

import cc.fascinated.fascinatedutils.mixin.guirenderstate.inventorytweaks.GuiGraphicsExtractorTooltipInvoker;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.ContainerPreviewModule;
import lombok.experimental.UtilityClass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Draws the Container Preview tooltip through this game version's tooltip invoker. The preview's content comes from
 * {@link ContainerPreviewPainter}; this class only hands the lines to the vanilla tooltip path.
 */
@UtilityClass
public class ContainerPreviewRenderer {

    /**
     * Replaces the hovered container item's tooltip with a grid preview of its contents, drawn through the vanilla tooltip path.
     *
     * @param module      the Container Preview module whose enabled state gates the preview
     * @param graphics    the graphics to draw with
     * @param hoveredSlot the slot under the cursor, may be null
     * @param mouseX      the cursor x position
     * @param mouseY      the cursor y position
     * @return true if the preview was queued and the vanilla tooltip should be skipped
     */
    public static boolean renderPreview(ContainerPreviewModule module, GuiGraphicsExtractor graphics, Slot hoveredSlot, int mouseX, int mouseY) {
        ItemStack stack = ContainerPreviewPainter.previewedStack(module, hoveredSlot);
        if (stack == null) {
            return false;
        }
        List<ClientTooltipComponent> lines = ContainerPreviewPainter.tooltipLines(stack);
        if (lines == null) {
            return false;
        }
        ((GuiGraphicsExtractorTooltipInvoker) graphics).alumite$setTooltipForNextFrame(Minecraft.getInstance().font, lines, mouseX, mouseY, DefaultTooltipPositioner.INSTANCE, stack.get(DataComponents.TOOLTIP_STYLE), true);
        return true;
    }
}
