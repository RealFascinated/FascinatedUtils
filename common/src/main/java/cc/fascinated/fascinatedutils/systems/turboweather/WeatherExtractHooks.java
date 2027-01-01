package cc.fascinated.fascinatedutils.systems.turboweather;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Turbo weather's per-column caches for the weather extract: heights, precipitation and light are read from the cache when
 * a column is fresh, and computed by the vanilla call and stored otherwise. The weather mixins only hook the vanilla calls
 * and delegate here.
 */
public class WeatherExtractHooks {
    private static final Biome.Precipitation[] PRECIPITATIONS = Biome.Precipitation.values();

    /**
     * Prepares the weather caches for one extraction pass of a level.
     *
     * @param level the level the weather is extracted for
     */
    public void beginFrame(Level level) {
        AlumiteRuntime.INSTANCE.getTurboWeather().beginFrame(level.getGameTime(), level);
    }

    /**
     * Returns the terrain height of a column, from the cache when it is fresh.
     *
     * @param level the level the column belongs to
     * @param types the heightmap type to read
     * @param x the block x of the column
     * @param z the block z of the column
     * @param original the vanilla height lookup, called on a miss or when turbo weather is off
     * @return the height of the column
     */
    public int cachedHeight(Level level, Heightmap.Types types, int x, int z, Operation<Integer> original) {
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

    /**
     * Returns the cached precipitation of a column, or {@code null} when turbo weather is off or the column is not cached.
     * A {@code null} result is followed by the vanilla lookup and {@link #storePrecipitation(Biome.Precipitation)}.
     *
     * @param pos the block position whose column is read
     * @return the cached precipitation, or {@code null} when the caller must compute it
     */
    public Biome.Precipitation cachedPrecipitation(BlockPos pos) {
        TurboWeather weather = AlumiteRuntime.INSTANCE.getTurboWeather();
        if (!weather.isEnabled()) {
            return null;
        }
        TurboWeather.ColumnTable table = weather.precipitations();
        if (table.find(pos.getX(), pos.getZ(), pos.asLong())) {
            return PRECIPITATIONS[table.found()];
        }
        return null;
    }

    /**
     * Stores the precipitation computed after a miss in {@link #cachedPrecipitation(BlockPos)}. Does nothing while turbo
     * weather is off.
     *
     * @param precipitation the precipitation the vanilla lookup returned
     */
    public void storePrecipitation(Biome.Precipitation precipitation) {
        TurboWeather weather = AlumiteRuntime.INSTANCE.getTurboWeather();
        if (weather.isEnabled()) {
            weather.precipitations().store(precipitation.ordinal());
        }
    }

    /**
     * Returns the packed light of a column, from the cache when it is fresh.
     *
     * @param getter the block getter the light is read from
     * @param pos the block position whose column is read
     * @param original the vanilla light lookup, called on a miss or when turbo weather is off
     * @return the packed light coordinates
     */
    public int cachedLight(BlockGetter getter, BlockPos pos, Operation<Integer> original) {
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
