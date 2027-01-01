package cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render;

import cc.fascinated.fascinatedutils.common.item.ItemStackSizeCalculator;
import cc.fascinated.fascinatedutils.mixin.guirenderstate.inventorytweaks.GuiGraphicsTooltipInvoker;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.ContainerPreviewModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.itemtooltip.ItemTooltipModule;
import lombok.experimental.UtilityClass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the Container Preview tooltip: the hovered container's contents, drawn through the vanilla tooltip path.
 * Kept out of the module so the module holds only settings.
 */
@UtilityClass
public class ContainerPreviewRenderer {

    /**
     * Replaces the hovered container item's tooltip with a grid preview of its contents, drawn through the vanilla tooltip path.
     *
     * @param module the Container Preview module whose enabled state gates the preview
     * @param graphics the graphics extractor to draw with
     * @param hoveredSlot the slot under the cursor, may be null
     * @param mouseX the cursor x position
     * @param mouseY the cursor y position
     * @return true if the preview was queued and the vanilla tooltip should be skipped
     */
    public static boolean renderPreview(ContainerPreviewModule module, GuiGraphics graphics, Slot hoveredSlot, int mouseX, int mouseY) {
        if (!module.isEnabled() || hoveredSlot == null) {
            return false;
        }
        ItemStack stack = hoveredSlot.getItem();
        if (stack.isEmpty()) {
            return false;
        }
        List<ItemStack> contents = readContents(stack);
        if (contents == null || contents.stream().allMatch(ItemStack::isEmpty)) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        List<ClientTooltipComponent> lines = new ArrayList<>();
        lines.add(ClientTooltipComponent.create(stack.getStyledHoverName().getVisualOrderText()));
        lines.add(new ClientContainerPreviewTooltip(contents));
        ItemTooltipModule itemTooltipModule = ModuleRegistry.INSTANCE.getModule(ItemTooltipModule.class).orElse(null);
        if (itemTooltipModule != null && itemTooltipModule.isEnabled() && itemTooltipModule.getShowItemSize().isEnabled()) {
            for (TextLine sizeLine : itemTooltipModule.itemSizeLines(ItemStackSizeCalculator.INSTANCE.getStackSize(stack))) {
                lines.add(ClientTooltipComponent.create(((MinecraftTextLine) sizeLine).getContents().getVisualOrderText()));
            }
        }
        ((GuiGraphicsTooltipInvoker) graphics).alumite$setTooltipForNextFrame(minecraft.font, lines, mouseX, mouseY, DefaultTooltipPositioner.INSTANCE, stack.get(DataComponents.TOOLTIP_STYLE), true);
        return true;
    }

    /**
     * Reads the items a container stack holds: the ender chest for the player, a container component, or a bundle.
     *
     * @param stack the hovered stack
     * @return the stored items, or {@code null} when the stack holds nothing readable
     */
    private static List<ItemStack> readContents(ItemStack stack) {
        if (stack.is(Items.ENDER_CHEST)) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null) {
                return null;
            }
            List<ItemStack> items = new ArrayList<>();
            for (int slot = 0; slot < minecraft.player.getEnderChestInventory().getContainerSize(); slot++) {
                items.add(minecraft.player.getEnderChestInventory().getItem(slot));
            }
            return items;
        }
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null) {
            NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
            container.copyInto(items);
            return items;
        }
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null && !bundle.isEmpty()) {
            List<ItemStack> bundled = new ArrayList<>();
            for (ItemStack bundledStack : bundle.items()) {
                bundled.add(bundledStack);
            }
            return bundled;
        }
        return null;
    }
}
