package cc.fascinated.fascinatedutils.event.impl;

/**
 * Fired when the local player dies, with the position of the death.
 *
 * @param x death position on the X axis
 * @param y death position on the Y axis
 * @param z death position on the Z axis
 */
public record PlayerDeathEvent(double x, double y, double z) {}
