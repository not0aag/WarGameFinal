package com.alen.war.engine;

/**
 * Observer of engine events. Implementations must not mutate the game.
 */
@FunctionalInterface
public interface WarListener {
    void onEvent(WarEvent event);
}
