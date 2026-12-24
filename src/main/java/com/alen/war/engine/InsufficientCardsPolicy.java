package com.alen.war.engine;

/**
 * What happens when a player cannot cover a full war (face-down cards plus a face-up card).
 */
public enum InsufficientCardsPolicy {
    /**
     * The player forfeits the war. Remaining cards they still hold are added to the pile
     * so nothing is lost, then they are eliminated if their hand is empty.
     */
    LOSE_IMMEDIATELY,
    /**
     * The player puts as many face-down cards as they can spare and uses their last card
     * (or last remaining cards) as the face-up battle card.
     */
    LAST_CARD_FACE_UP,
    /**
     * The player commits every remaining card: all but the last face-down, last face-up.
     */
    ALL_IN
}
