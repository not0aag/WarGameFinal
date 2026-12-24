package com.alen.war.engine;

/**
 * How a winner places captured cards on the bottom of their hand.
 */
public enum CollectOrder {
    /** Keep the pile in the order it was collected. */
    AS_WON,
    /** Shuffle the pile before placing it under the winner's remaining cards. */
    SHUFFLED
}
