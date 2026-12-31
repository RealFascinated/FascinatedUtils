package cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

import java.util.ArrayList;
import java.util.List;

/**
 * Copies the items stored in a bundle for the container preview. Lives per version because the bundle API differs
 * between game versions.
 */
public class BundleItems {

    /**
     * Returns a list holding every item in the bundle, in bundle order.
     *
     * @param contents the bundle contents to copy from
     * @return a new list holding one entry per bundled item
     */
    public static List<ItemStack> copies(BundleContents contents) {
        List<ItemStack> bundled = new ArrayList<>();
        for (ItemStack bundledStack : contents.items()) {
            bundled.add(bundledStack);
        }
        return bundled;
    }
}
