package cc.fascinated.fascinatedutils.platform.client;

import cc.fascinated.fascinatedutils.platform.gui.AssetId;

/**
 * Reads local player state without wrapping the player entity.
 */
public interface PlayerView {
    /**
     * Checks for a local player.
     *
     * @return whether a local player is present
     */
    boolean present();

    /**
     * Reads the player’s X position.
     *
     * @return the world X coordinate
     */
    double x();

    /**
     * Reads the player’s Y position.
     *
     * @return the world Y coordinate
     */
    double y();

    /**
     * Reads the player’s Z position.
     *
     * @return the world Z coordinate
     */
    double z();

    /**
     * Reads the player’s yaw.
     *
     * @return the yaw in degrees
     */
    float yaw();

    /**
     * Checks the sprint state.
     *
     * @return whether the player is sprinting
     */
    boolean isSprinting();

    /**
     * Checks the flight state.
     *
     * @return whether the player is flying
     */
    boolean isFlying();

    /**
     * Reads the player’s current dimension.
     *
     * @return the dimension asset name
     */
    AssetId dimension();

    /**
     * Reads the world day.
     *
     * @return the day number for the current world
     */
    long worldDay();

    /**
     * Reads the biome at the player's position.
     *
     * @return the biome's registered name, such as {@code minecraft:plains}
     */
    String biome();

    /**
     * Reads a counter that changes whenever the local player or its level is replaced, such as on respawn or a
     * dimension change. Callers compare it for equality only.
     *
     * @return the current generation
     */
    int generation();
}
