package cc.fascinated.fascinatedutils.mixin.levelextractor.render;

import cc.fascinated.fascinatedutils.systems.turboparticles.ParticleLightCache;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.BlockAndLightGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.ToIntBiFunction;

@Mixin(Particle.class)
public class ParticleLightCoordsMixin {
    @Unique
    private static final ParticleLightCache ALUMITE$LIGHT_CACHE = new ParticleLightCache();
    @Unique
    private static final ToIntBiFunction<BlockAndLightGetter, BlockPos> ALUMITE$VANILLA_LIGHT = LevelRenderer::getLightCoords;

    // A fresh block position per particle per frame is only read by the chunk test and the light lookup right after it,
    // so the cache's single scratch position is enough.
    @Redirect(method = "getLightCoords", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;containing(DDD)Lnet/minecraft/core/BlockPos;"))
    private static BlockPos alumite$reuseBlockPos(double particleX, double particleY, double particleZ) {
        return ALUMITE$LIGHT_CACHE.scratchPosFor(particleX, particleY, particleZ);
    }

    @Redirect(method = "getLightCoords", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightCoords(Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/core/BlockPos;)I"))
    private static int alumite$cachedLightCoords(BlockAndLightGetter level, BlockPos pos) {
        return ALUMITE$LIGHT_CACHE.lightCoords(level, pos, ALUMITE$VANILLA_LIGHT);
    }
}
