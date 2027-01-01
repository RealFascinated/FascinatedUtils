package cc.fascinated.fascinatedutils.mixin.levelextractor.weather;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.turboweather.WeatherExtractHooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
public class WeatherEffectRendererMixin {
    @Unique
    private static final PerfProbe.Section ALUMITE$WEATHER_EXTRACT = PerfProbe.INSTANCE.section("weather.extract");
    @Unique
    private static final WeatherExtractHooks ALUMITE$HOOKS = new WeatherExtractHooks();

    @Unique
    private long alumite$weatherStart;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void alumite$weatherBegin(ClientLevel level, float partialTicks, Vec3 cameraPosition, WeatherRenderState renderState, CallbackInfo callbackInfo) {
        alumite$weatherStart = PerfProbe.INSTANCE.begin();
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void alumite$weatherEnd(ClientLevel level, float partialTicks, Vec3 cameraPosition, WeatherRenderState renderState, CallbackInfo callbackInfo) {
        ALUMITE$WEATHER_EXTRACT.end(alumite$weatherStart);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void alumite$beginWeatherFrame(ClientLevel level, float partialTicks, Vec3 cameraPosition, WeatherRenderState renderState, CallbackInfo callbackInfo) {
        ALUMITE$HOOKS.beginFrame(level);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int alumite$cachedHeight(ClientLevel level, Heightmap.Types types, int x, int z, Operation<Integer> original) {
        return ALUMITE$HOOKS.cachedHeight(level, types, x, z, original);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private Biome.Precipitation alumite$cachedPrecipitation(ClientLevel level, BlockPos pos, Operation<Biome.Precipitation> original) {
        Biome.Precipitation cached = ALUMITE$HOOKS.cachedPrecipitation(pos);
        if (cached != null) {
            return cached;
        }
        Biome.Precipitation precipitation = original.call(level, pos);
        ALUMITE$HOOKS.storePrecipitation(precipitation);
        return precipitation;
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/LightCoordsUtil;getLightCoords(Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int alumite$cachedLight(BlockAndLightGetter getter, BlockPos pos, Operation<Integer> original) {
        return ALUMITE$HOOKS.cachedLight(getter, pos, original);
    }
}
