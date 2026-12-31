package cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render;

import cc.fascinated.fascinatedutils.common.item.ItemStackSizeCalculator;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.ContainerPreviewModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.itemtooltip.ItemTooltipModule;
import lombok.experimental.UtilityClass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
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
 * The game-independent part of the Container Preview tooltip: which stack is previewed and the lines the vanilla tooltip
 * draws for it. Each game version's {@code ContainerPreviewRenderer} hands these lines to its own tooltip invoker.
 */
@UtilityClass
public class ContainerPreviewPainter {

    /**
     * Returns the hovered stack when the Container Preview is enabled and the hovered slot holds a stack.
     *
     * @param module      the Container Preview module whose enabled state gates the preview
     * @param hoveredSlot the slot under the cursor, may be null
     * @return the hovered stack, or null when no preview applies
     */
    public static ItemStack previewedStack(ContainerPreviewModule module, Slot hoveredSlot) {
        if (!module.isEnabled() || hoveredSlot == null) {
            return null;
        }
        ItemStack stack = hoveredSlot.getItem();
        return stack.isEmpty() ? null : stack;
    }

    /**
     * Builds the tooltip lines for a container stack: its name, the grid of its contents and the item size lines when
     * the item tooltip shows them.
     *
     * @param stack the hovered container stack
     * @return the tooltip lines, or null when the stack holds no items to preview
     */
    public static List<ClientTooltipComponent> tooltipLines(ItemStack stack) {
        List<ItemStack> contents = readContents(stack);
        if (contents == null || contents.stream().allMatch(ItemStack::isEmpty)) {
            return null;
        }
        List<ClientTooltipComponent> lines = new ArrayList<>();
        lines.add(ClientTooltipComponent.create(stack.getStyledHoverName().getVisualOrderText()));
        lines.add(new ClientContainerPreviewTooltip(contents));
        ItemTooltipModule itemTooltipModule = ModuleRegistry.INSTANCE.getModule(ItemTooltipModule.class).orElse(null);
        if (itemTooltipModule != null && itemTooltipModule.isEnabled() && itemTooltipModule.getShowItemSize().isEnabled()) {
            for (TextLine sizeLine : itemTooltipModule.itemSizeLines(ItemStackSizeCalculator.INSTANCE.getStackSize(stack))) {
                lines.add(ClientTooltipComponent.create(((MinecraftTextLine) sizeLine).getContents().getVisualOrderText()));
            }
        }
        return lines;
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
            return BundleItems.copies(bundle);
        }
        return null;
    }
}
