package cc.fascinated.fascinatedutils.platform.client.player;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;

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
     * Checks whether the sprint key is held, regardless of whether the player is actually sprinting.
     *
     * @return whether the sprint key is down
     */
    boolean sprintKeyDown();

    /**
     * Checks the flight state. A player riding another entity is never flying, even with the flying ability set.
     *
     * @return whether the player is flying
     */
    boolean isFlying();

    /**
     * Checks the game mode that can fly and move freely without the sprint boost, creative or spectator.
     *
     * @return whether the player is in creative or spectator mode
     */
    boolean isCreativeOrSpectator();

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
     * Reads the lowest block height of the current world.
     *
     * @return the minimum Y coordinate, or zero when no world is loaded
     */
    int worldMinY();

    /**
     * Reads the highest block height of the current world.
     *
     * @return the maximum Y coordinate, or zero when no world is loaded
     */
    int worldMaxY();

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
