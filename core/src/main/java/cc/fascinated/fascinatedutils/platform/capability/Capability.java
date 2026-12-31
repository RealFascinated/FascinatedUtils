package cc.fascinated.fascinatedutils.platform.capability;

/**
 * A platform feature that can be unavailable on a particular target.
 */
public enum Capability {
    /**
     * Entity render culling.
     */
    ENTITY_CULLING,
    /**
     * Skipping eligible entity ticks.
     */
    ENTITY_TICK_SKIP,
    /**
     * Caching block models.
     */
    BLOCK_MODEL_CACHE,
    /**
     * Asynchronous particle ticking.
     */
    ASYNC_PARTICLE_TICK,
    /**
     * Particle render culling.
     */
    PARTICLE_CULLING,
    /**
     * Caching weather rendering data.
     */
    WEATHER_CACHE,
    /**
     * Culling back faces for eligible geometry.
     */
    BACK_FACE_CULLING,
    /**
     * Integration with Iris shader packs.
     */
    IRIS_INTEGRATION
}
