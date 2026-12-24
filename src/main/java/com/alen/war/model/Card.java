package com.alen.war.model;

import java.util.Objects;

/**
 * Immutable playing card. Comparison uses ace-high rank order and ignores suit.
 */
public record Card(Suit suit, Rank rank) implements Comparable<Card> {

    public Card {
        Objects.requireNonNull(suit, "suit");
        Objects.requireNonNull(rank, "rank");
    }

    public static Card of(Suit suit, Rank rank) {
        return new Card(suit, rank);
    }

    public int battleValue(boolean acesHigh) {
        return rank.battleValue(acesHigh);
    }

    /**
     * Compare two cards for a battle. Suit is consulted only when {@code suitTiebreaker} is true.
     *
     * @return negative if this card loses, positive if it wins, zero on a true tie
     */
    public int compareBattle(Card other, boolean acesHigh, boolean suitTiebreaker) {
        int rankCmp = Integer.compare(battleValue(acesHigh), other.battleValue(acesHigh));
        if (rankCmp != 0 || !suitTiebreaker) {
            return rankCmp;
        }
        return Integer.compare(suit.strength(), other.suit.strength());
    }

    public String shortName() {
        return rank.label() + suit.symbol();
    }

    public String displayName() {
        return rank.displayName() + " of " + suit.displayName();
    }

    @Override
    public int compareTo(Card other) {
        int rankCmp = Integer.compare(rank.value(), other.rank.value());
        if (rankCmp != 0) {
            return rankCmp;
        }
        return Integer.compare(suit.strength(), other.suit.strength());
    }

    @Override
    public String toString() {
        return rank.label() + " of " + suit.displayName();
    }
}
