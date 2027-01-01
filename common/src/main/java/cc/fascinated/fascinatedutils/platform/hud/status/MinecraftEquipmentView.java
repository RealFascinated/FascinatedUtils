package cc.fascinated.fascinatedutils.platform.hud.status;

import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;
import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcons;
import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the local player's equipment from the vanilla client. The equipment is fingerprinted and inventory totals are
 * summed once per player tick, not every frame.
 */
public class MinecraftEquipmentView implements EquipmentView {

    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int OFF_HAND_ROW_INDEX = ARMOR_SLOTS.length;
    private static final int MAIN_HAND_ROW_INDEX = ARMOR_SLOTS.length + 1;
    private static final int ROW_COUNT = MAIN_HAND_ROW_INDEX + 1;
    private static final Row EMPTY_ROW = new Row(true, null, null, 0, 0, 0, false);

    private final Map<Item, Integer> inventoryTotals = new HashMap<>();
    private int inventoryTotalsTick = -1;
    private Player inventoryTotalsPlayer;
    private final HudInputSignature tickSignature = new HudInputSignature();
    private Player hashedPlayer;
    private int hashedTick;

    @Override
    public void hashInto(HudInputSignature signature) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            hashedPlayer = null;
            return;
        }
        if (hashedPlayer != player || hashedTick != player.tickCount) {
            tickSignature.reset();
            hashEquipment(player, tickSignature);
            hashedPlayer = player;
            hashedTick = player.tickCount;
        }
        signature.add(tickSignature.value());
    }

    private void hashEquipment(Player player, HudInputSignature signature) {
        for (int rowIndex = 0; rowIndex < ROW_COUNT; rowIndex++) {
            ItemStack stack = stackForRow(player, rowIndex);
            signature.add(stack.isEmpty());
            if (stack.isEmpty()) {
                continue;
            }
            signature.add(stack.getCount()).add(ItemStack.hashItemAndComponents(stack));
            if (isTotalledItem(stack)) {
                signature.add(inventoryTotal(player, stack.getItem()));
            }
        }
    }

    @Override
    public List<Row> read() {
        List<Row> rows = new ArrayList<>(ROW_COUNT);
        Player player = Minecraft.getInstance().player;
        for (int rowIndex = 0; rowIndex < ROW_COUNT; rowIndex++) {
            rows.add(player == null ? EMPTY_ROW : rowFor(stackForRow(player, rowIndex), player));
        }
        return rows;
    }

    @Override
    public List<Row> readPreview() {
        List<Row> rows = new ArrayList<>(ROW_COUNT);
        for (int rowIndex = 0; rowIndex < ROW_COUNT; rowIndex++) {
            rows.add(rowFor(editorPreviewStackForRow(rowIndex), null));
        }
        return rows;
    }

    /**
     * Builds the row for one stack.
     *
     * @param stack  the stack in the slot
     * @param player the local player whose inventory supplies the totals, or {@code null} for the editor preview
     * @return the row describing the stack
     */
    private Row rowFor(ItemStack stack, Player player) {
        if (stack.isEmpty()) {
            return EMPTY_ROW;
        }
        ItemIcon icon = ItemIcons.icon(stack);
        int inventoryTotal = player != null && isTotalledItem(stack) ? inventoryTotal(player, stack.getItem()) : 0;
        ItemIcon totalIcon = inventoryTotal > 0 ? ItemIcons.icon(stack.copyWithCount(inventoryTotal)) : icon;
        return new Row(false, icon, totalIcon, inventoryTotal, stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage(), stack.has(DataComponents.UNBREAKABLE));
    }

    /**
     * Whether a stack's count is shown as the player's total across the inventory: undamageable items that stack.
     *
     * @param stack the stack to check
     * @return whether the stack's total applies
     */
    private static boolean isTotalledItem(ItemStack stack) {
        return stack.getMaxDamage() <= 0 && stack.getMaxStackSize() > 1;
    }

    private static ItemStack stackForRow(Player player, int rowIndex) {
        if (rowIndex < ARMOR_SLOTS.length) {
            return player.getItemBySlot(ARMOR_SLOTS[rowIndex]);
        }
        if (rowIndex == OFF_HAND_ROW_INDEX) {
            return player.getOffhandItem();
        }
        return player.getMainHandItem();
    }

    private static ItemStack editorPreviewStackForRow(int rowIndex) {
        return switch (rowIndex) {
            case 0 -> ItemIcons.previewStack(Items.DIAMOND_HELMET);
            case 1 -> ItemIcons.previewStack(Items.DIAMOND_CHESTPLATE);
            case 2 -> ItemIcons.previewStack(Items.DIAMOND_LEGGINGS);
            case 3 -> ItemIcons.previewStack(Items.DIAMOND_BOOTS);
            case 4 -> ItemIcons.previewStack(Items.SHIELD);
            case 5 -> ItemIcons.previewStack(Items.DIAMOND_SWORD);
            default -> ItemStack.EMPTY;
        };
    }

    /**
     * The player's total of one item across the inventory, summed once per player tick.
     *
     * @param player the local player
     * @param item   the item to total
     * @return the total count, or 0 when the inventory holds none
     */
    private int inventoryTotal(Player player, Item item) {
        if (inventoryTotalsPlayer != player || inventoryTotalsTick != player.tickCount) {
            inventoryTotals.clear();
            var inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack slotStack = inventory.getItem(slot);
                if (!slotStack.isEmpty()) {
                    inventoryTotals.merge(slotStack.getItem(), slotStack.getCount(), Integer::sum);
                }
            }
            inventoryTotalsPlayer = player;
            inventoryTotalsTick = player.tickCount;
        }
        return inventoryTotals.getOrDefault(item, 0);
    }
}
