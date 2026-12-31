package cc.fascinated.fascinatedutils.mixin.levelextractor.weather;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.systems.turboweather.TurboWeather;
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
    private static final Biome.Precipitation[] PRECIPITATIONS = Biome.Precipitation.values();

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
        AlumiteRuntime.INSTANCE.getTurboWeather().beginFrame(level.getGameTime(), level);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int alumite$cachedHeight(ClientLevel level, Heightmap.Types types, int x, int z, Operation<Integer> original) {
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

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private Biome.Precipitation alumite$cachedPrecipitation(ClientLevel level, BlockPos pos, Operation<Biome.Precipitation> original) {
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

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/LightCoordsUtil;getLightCoords(Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int alumite$cachedLight(BlockAndLightGetter getter, BlockPos pos, Operation<Integer> original) {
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
