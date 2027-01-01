package cc.fascinated.fascinatedutils.mixin.common.gui;

import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin implements ItemIcon {
    @Shadow
    public abstract boolean isEmpty();

    @Override
    public boolean isEmptyIcon() {
        return isEmpty();
    }
}
