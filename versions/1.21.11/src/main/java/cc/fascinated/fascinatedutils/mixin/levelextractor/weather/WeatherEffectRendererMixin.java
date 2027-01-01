package cc.fascinated.fascinatedutils.mixin.levelextractor.weather;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.systems.turboweather.TurboWeather;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.LevelRenderer;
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

@Mixin(WeatherEffectRenderer.class)
public class WeatherEffectRendererMixin {
    @Unique
    private static final Biome.Precipitation[] PRECIPITATIONS = Biome.Precipitation.values();

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void alumite$beginWeatherFrame(Level level, int ticks, float partialTick, Vec3 cameraPosition, WeatherRenderState reusedState, CallbackInfo callbackInfo) {
        AlumiteRuntime.INSTANCE.getTurboWeather().beginFrame(level.getGameTime(), level);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int alumite$cachedHeight(Level level, Heightmap.Types types, int x, int z, Operation<Integer> original) {
        TurboWeather weather = AlumiteRuntime.INSTANCE.getTurboWeather();
        if (!weather.isEnabled()) {
            return original.call(level, types, x, z);
        }
        TurboWeather.ColumnTable table = weather.heights();
        if (table.find(x, z, BlockPos.asLong(x, 0, z))) {
            return table.found();
        }
        return table.store(original.call(level, types, x, z));
    }

    @WrapMethod(method = "getPrecipitationAt")
    private Biome.Precipitation alumite$cachedPrecipitation(Level level, BlockPos pos, Operation<Biome.Precipitation> original) {
        TurboWeather weather = AlumiteRuntime.INSTANCE.getTurboWeather();
        if (!weather.isEnabled()) {
            return original.call(level, pos);
        }
        TurboWeather.ColumnTable table = weather.precipitations();
        if (table.find(pos.getX(), pos.getZ(), pos.asLong())) {
            return PRECIPITATIONS[table.found()];
        }
        Biome.Precipitation precipitation = original.call(level, pos);
        table.store(precipitation.ordinal());
        return precipitation;
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int alumite$cachedLight(BlockAndTintGetter getter, BlockPos pos, Operation<Integer> original) {
        TurboWeather weather = AlumiteRuntime.INSTANCE.getTurboWeather();
        if (!weather.isEnabled()) {
            return original.call(getter, pos);
        }
        TurboWeather.ColumnTable table = weather.lights();
        if (table.find(pos.getX(), pos.getZ(), pos.asLong())) {
            return table.found();
        }
        return table.store(original.call(getter, pos));
    }
}
