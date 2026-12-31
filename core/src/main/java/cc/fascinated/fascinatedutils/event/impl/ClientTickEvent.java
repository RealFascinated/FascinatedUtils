package cc.fascinated.fascinatedutils.event.impl;

/**
 * Fired once per client tick after the keybind callbacks run. Carries no game objects so core listeners can subscribe;
 * platform listeners read the game state themselves.
 */
public record ClientTickEvent() {}
