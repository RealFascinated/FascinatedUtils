package cc.fascinated.fascinatedutils.event.impl.lifecycle;

/**
 * Fired when the game client begins shutting down. Carries no game objects so core listeners can subscribe.
 */
public record ClientStoppingEvent() {}
