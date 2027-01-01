package cc.fascinated.fascinatedutils.systems.turboweather;

import cc.fascinated.fascinatedutils.systems.settings.Settings;

import lombok.Getter;

import java.lang.ref.WeakReference;
import java.util.Arrays;

public class TurboWeather {
    private static final int TABLE_BITS = 6;
    private static final int TABLE_MASK = (1 << TABLE_BITS) - 1;
    private static final int TABLE_SIZE = 1 << (TABLE_BITS * 2);
    // A column's terrain data is reused for this many ticks; each column refreshes on its own offset so the work is spread out.
    private static final int REFRESH_TICKS = 10;

    private final ColumnTable heights = new ColumnTable();
    private final ColumnTable precipitations = new ColumnTable();
    private final ColumnTable lights = new ColumnTable();

    private final Settings settings;
    @Getter
    private boolean enabled;

    /**
     * Creates the weather cache, which stays empty while the turbo weather setting is off.
     *
     * @param settings the global settings holding the turbo weather toggle
     */
    public TurboWeather(Settings settings) {
        this.settings = settings;
    }

    /**
     * Prepares the caches for one weather extraction pass.
     *
     * @param gameTime      the level's game time, which picks each column's refresh bucket
     * @param levelIdentity the level the weather is extracted for; a different identity empties the caches
     */
    public void beginFrame(long gameTime, Object levelIdentity) {
        enabled = settings.getTurboWeather().isEnabled() && !settings.getTurboWeather().isLocked();
        if (!enabled) {
            // Forget the level so re-enabling starts from an empty cache.
            heights.forget();
            precipitations.forget();
            lights.forget();
            return;
        }
        heights.begin(gameTime, levelIdentity);
        precipitations.begin(gameTime, levelIdentity);
        lights.begin(gameTime, levelIdentity);
    }

    public ColumnTable heights() {
        return heights;
    }

    public ColumnTable precipitations() {
        return precipitations;
    }

    public ColumnTable lights() {
        return lights;
    }

    /**
     * Direct-mapped cache of one int per world column, keyed by the packed position and a refresh bucket.
     */
    public class ColumnTable {
        private final long[] keys = new long[TABLE_SIZE];
        private final int[] buckets = new int[TABLE_SIZE];
        private final int[] values = new int[TABLE_SIZE];
        private WeakReference<Object> cachedLevel = new WeakReference<>(null);
        private long gameTime;
        private int slot;
        private int bucket;
        private long key;
        private int found;
        private int lookups;
        private int hits;
        @Getter
        private int lastLookups;
        @Getter
        private int lastHits;

        private ColumnTable() {
            clear();
        }

        /**
         * Starts a frame: keeps the stats, adopts the game time and empties the table when the level changed.
         *
         * @param gameTime      the level's game time for this frame
         * @param levelIdentity the level the values belong to
         */
        private void begin(long gameTime, Object levelIdentity) {
            snapshotAndReset();
            this.gameTime = gameTime;
            if (cachedLevel.get() != levelIdentity) {
                cachedLevel = new WeakReference<>(levelIdentity);
                clear();
            }
        }

        /**
         * Forgets the level so the next {@link #begin(long, Object)} starts from an empty table.
         */
        private void forget() {
            cachedLevel = new WeakReference<>(null);
        }

        private void snapshotAndReset() {
            if (lookups == 0) {
                // No lookups this frame (no precipitation): keep the last real stats for the debug screen.
                return;
            }
            lastLookups = lookups;
            lastHits = hits;
            lookups = 0;
            hits = 0;
        }

        private void clear() {
            Arrays.fill(buckets, -1);
        }

        /**
         * Looks up a cached value; on a miss the caller computes it and passes it to {@link #store(int)}.
         *
         * @param x       the block x
         * @param z       the block z
         * @param packed  the packed position the value depends on
         * @return whether a fresh value was found, readable with {@link #found()}
         */
        public boolean find(int x, int z, long packed) {
            slot = (x & TABLE_MASK) | ((z & TABLE_MASK) << TABLE_BITS);
            bucket = (int) ((gameTime + slot % REFRESH_TICKS) / REFRESH_TICKS);
            key = packed;
            lookups++;
            if (buckets[slot] == bucket && keys[slot] == key) {
                hits++;
                found = values[slot];
                return true;
            }
            return false;
        }

        public int found() {
            return found;
        }

        /**
         * Stores the value computed after a missed {@link #find(int, int, long)}.
         *
         * @param value the computed value
         * @return the same value
         */
        public int store(int value) {
            keys[slot] = key;
            buckets[slot] = bucket;
            values[slot] = value;
            return value;
        }
    }
}
