package com.alen.war.model;

import java.util.ArrayList;
import java.util.List;

/**
 * War participant. {@link #play()} draws the top card. {@link #warHand(int)} draws up to
 * {@code count} face-down cards and never removes cards the player does not have.
 */
public class WarPlayer extends Player {

    public WarPlayer(String name) {
        super(name);
    }

    @Override
    public Card play() {
        return playCard();
    }

    /**
     * Draws up to {@code count} face-down cards. If the player has fewer than {@code count}
     * cards, every remaining card is taken rather than silently dropping the request.
     */
    public List<Card> warHand(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("War face-down count must be >= 0");
        }
        List<Card> warCards = new ArrayList<>();
        int take = Math.min(count, getHandSize());
        for (int i = 0; i < take; i++) {
            warCards.add(playCard());
        }
        return warCards;
    }

    /**
     * Original three-card war draw, kept for familiarity.
     */
    public List<Card> warHand() {
        return warHand(3);
    }
}
