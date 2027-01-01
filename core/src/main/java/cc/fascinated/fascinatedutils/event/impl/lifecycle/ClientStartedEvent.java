package cc.fascinated.fascinatedutils.event.impl.lifecycle;

/**
 * Fired once the game client has finished starting. Carries no game objects so core listeners can subscribe.
 */
public record ClientStartedEvent() {}
