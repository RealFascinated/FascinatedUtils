package cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;

import java.util.List;

/**
 * Copies the items stored in a bundle for the container preview. Lives per version because the
 * bundle API changed how the copies are produced.
 */
public class BundleItems {

    /**
     * Returns fresh copies of every item in the bundle, in bundle order.
     *
     * @param contents the bundle contents to copy from
     * @return a new list holding one copy per bundled item
     */
    public static List<ItemStack> copies(BundleContents contents) {
        return contents.items().stream().map(ItemStackTemplate::create).toList();
    }
}
