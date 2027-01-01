package cc.fascinated.fascinatedutils.mixin.levelextractor.blockoutline;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline.BlockOutlineModule;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Optional;

@Mixin(LevelRenderer.class)
public class BlockOutlineMixin {

    @Unique
    private static int alumite$resolveColor(int defaultColor) {
        Optional<BlockOutlineModule> module = ModuleRegistry.INSTANCE.getModule(BlockOutlineModule.class);
        if (module.isPresent() && module.get().isEnabled() && module.get().getShowOutline().isEnabled()) {
            return module.get().getOutlineColor().getResolvedArgb();
        }
        return defaultColor;
    }

    @ModifyArg(method = "renderHitOutline", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShapeRenderer;renderShape(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/phys/shapes/VoxelShape;DDDIF)V", ordinal = 4), index = 6)
    private int alumite$modifyOutlineColor(int color) {
        return alumite$resolveColor(color);
    }
}
