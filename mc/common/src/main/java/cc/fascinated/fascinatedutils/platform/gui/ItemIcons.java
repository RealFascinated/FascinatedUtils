package cc.fascinated.fascinatedutils.platform.gui;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Caches native item stacks for UI icons and world-independent previews.
 */
public class ItemIcons {
    private static final Map<Item, ItemStack> PREVIEW_STACKS = new HashMap<>();
    private static final Map<Item, ItemStack> ICON_STACKS = new HashMap<>();

    /**
     * Builds a stack that renders before a world is loaded, for editor previews. It is backed by
     * {@link Holder#direct(Object, DataComponentMap)} so it never touches registry components, which are only bound
     * once a world loads, and carries the item model and a durability bar so previews show an overlay.
     *
     * @param item the item to preview
     * @return a shared preview stack, or {@link ItemStack#EMPTY} when the item is not registered
     */
    public static ItemStack previewStack(Item item) {
        return PREVIEW_STACKS.computeIfAbsent(item, ItemIcons::buildPreviewStack);
    }

    /**
     * Returns a shared single-item stack to use as an icon, so callers that show an item every frame do not allocate a
     * stack each time. The stack must only be drawn, never modified.
     *
     * @param item the item to show
     * @return a shared stack holding one of the item
     */
    public static ItemStack iconStack(Item item) {
        return ICON_STACKS.computeIfAbsent(item, ItemStack::new);
    }

    private static ItemStack buildPreviewStack(Item item) {
        ResourceKey<Item> key = BuiltInRegistries.ITEM.wrapAsHolder(item).unwrapKey().orElse(null);
        if (key == null) {
            return ItemStack.EMPTY;
        }
        DataComponentMap baseComponents = DataComponentMap.builder()
                .set(DataComponents.ITEM_MODEL, key.identifier())
                .set(DataComponents.MAX_DAMAGE, 100)
                .build();
        return new ItemStack(Holder.direct(item, baseComponents), 1, DataComponentPatch.EMPTY);
    }

    /**
     * Exposes the stack's draw handle without allocating a wrapper.
     *
     * @param stack the native stack
     * @return the icon implemented by the stack
     */
    public static ItemIcon icon(ItemStack stack) {
        return (ItemIcon) (Object) stack;
    }
}
