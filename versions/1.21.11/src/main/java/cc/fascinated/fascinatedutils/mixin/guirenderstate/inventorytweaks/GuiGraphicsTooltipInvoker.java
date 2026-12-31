package cc.fascinated.fascinatedutils.mixin.guirenderstate.inventorytweaks;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

/**
 * Calls the private tooltip path of {@link GuiGraphics} so a tooltip can be placed with a custom positioner.
 */
@Mixin(GuiGraphics.class)
public interface GuiGraphicsTooltipInvoker {
    /**
     * Queues a tooltip for the next frame at the given position.
     *
     * @param font            the font the lines are measured with
     * @param lines           the prepared tooltip lines
     * @param xo              the x offset of the tooltip
     * @param yo              the y offset of the tooltip
     * @param positioner      the positioner that places the tooltip on screen
     * @param style           the tooltip background style, or null for the default
     * @param replaceExisting whether to replace a tooltip that is already queued
     */
    @Invoker("setTooltipForNextFrameInternal")
    void alumite$setTooltipForNextFrame(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean replaceExisting);
}
