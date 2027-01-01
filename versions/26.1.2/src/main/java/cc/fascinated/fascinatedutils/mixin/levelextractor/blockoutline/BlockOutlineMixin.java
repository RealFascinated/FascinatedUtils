package cc.fascinated.fascinatedutils.mixin.levelextractor.blockoutline;

import cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline.BlockOutlineColor;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LevelRenderer.class)
public class BlockOutlineMixin {
    @Unique
    private static final BlockOutlineColor ALUMITE$OUTLINE_COLOR = new BlockOutlineColor();

    @ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true)
    private int alumite$modifyOutlineColor(int color) {
        return ALUMITE$OUTLINE_COLOR.resolveColor(color);
    }
}
