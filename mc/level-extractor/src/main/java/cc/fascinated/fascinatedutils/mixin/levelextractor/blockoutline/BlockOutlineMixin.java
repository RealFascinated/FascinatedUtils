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

    @ModifyArg(method = "submitHitOutline", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitShapeOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/client/renderer/rendertype/RenderType;IFZ)V", ordinal = 0), index = 3)
    private int alumite$modifyOutlineColor(int color) {
        return alumite$resolveColor(color);
    }
}
