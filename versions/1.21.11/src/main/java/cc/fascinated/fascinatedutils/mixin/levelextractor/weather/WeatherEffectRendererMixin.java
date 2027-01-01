package cc.fascinated.fascinatedutils.mixin.levelextractor.weather;

import cc.fascinated.fascinatedutils.systems.turboweather.WeatherExtractHooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.WeatherRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Caches the per-column weather lookups (heights, precipitation and light) for the weather extract pass. The cache
 * logic lives in {@link WeatherExtractHooks}; this mixin only routes vanilla's lookups through it.
 */
@Mixin(WeatherEffectRenderer.class)
public class WeatherEffectRendererMixin {
    @Unique
    private static final WeatherExtractHooks ALUMITE$HOOKS = new WeatherExtractHooks();

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void alumite$beginWeatherFrame(Level level, int ticks, float partialTick, Vec3 cameraPosition, WeatherRenderState reusedState, CallbackInfo callbackInfo) {
        ALUMITE$HOOKS.beginFrame(level);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int alumite$cachedHeight(Level level, Heightmap.Types types, int x, int z, Operation<Integer> original) {
        return ALUMITE$HOOKS.cachedHeight(level, types, x, z, original);
    }

    @WrapMethod(method = "getPrecipitationAt")
    private Biome.Precipitation alumite$cachedPrecipitation(Level level, BlockPos pos, Operation<Biome.Precipitation> original) {
        Biome.Precipitation cached = ALUMITE$HOOKS.cachedPrecipitation(pos);
        if (cached != null) {
            return cached;
        }
        Biome.Precipitation precipitation = original.call(level, pos);
        ALUMITE$HOOKS.storePrecipitation(precipitation);
        return precipitation;
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int alumite$cachedLight(BlockAndTintGetter getter, BlockPos pos, Operation<Integer> original) {
        return ALUMITE$HOOKS.cachedLight(getter, pos, original);
    }
}
