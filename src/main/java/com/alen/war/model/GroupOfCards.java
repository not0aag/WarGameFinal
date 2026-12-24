package com.alen.war.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * A pile of cards that can build a standard deck, shuffle with an injectable {@link Random},
 * and deal from the top. Named after the original {@code GroupOfCards} type.
 */
public final class GroupOfCards {

    private final List<Card> cards;

    public GroupOfCards() {
        this.cards = new ArrayList<>();
    }

    public GroupOfCards(List<Card> cards) {
        this.cards = new ArrayList<>(Objects.requireNonNull(cards, "cards"));
    }

    /**
     * Builds a 52-card deck in suit-then-rank order and shuffles it with {@code random}.
     */
    public static GroupOfCards standardShuffled(Random random) {
        return standardShuffled(random, Rank.TWO);
    }

    /**
     * Builds a deck containing every suit and every rank from {@code lowest} through ace.
     * A lowest rank of {@link Rank#TWO} yields the classic 52-card deck.
     */
    public static GroupOfCards standardShuffled(Random random, Rank lowest) {
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(lowest, "lowest");
        GroupOfCards deck = orderedDeck(lowest);
        deck.shuffle(random);
        return deck;
    }

    public static GroupOfCards orderedDeck(Rank lowest) {
        GroupOfCards deck = new GroupOfCards();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                if (rank.value() >= lowest.value()) {
                    deck.addCard(new Card(suit, rank));
                }
            }
        }
        return deck;
    }

    public void shuffle(Random random) {
        Collections.shuffle(cards, Objects.requireNonNull(random, "random"));
    }

    public Card dealCard() {
        if (cards.isEmpty()) {
            return null;
        }
        return cards.remove(0);
    }

    public void addCard(Card card) {
        cards.add(Objects.requireNonNull(card, "card"));
    }

    public void addAll(List<Card> more) {
        for (Card card : more) {
            addCard(card);
        }
    }

    public boolean isEmpty() {
        return cards.isEmpty();
    }

    public int size() {
        return cards.size();
    }

    public List<Card> cards() {
        return List.copyOf(cards);
    }

    public boolean hasUniqueCards() {
        Set<Card> unique = new LinkedHashSet<>(cards);
        return unique.size() == cards.size();
    }

    /**
     * Deals every card round-robin to the given players, starting with index 0.
     */
    public void deal(List<? extends Player> players) {
        if (players == null || players.isEmpty()) {
            throw new IllegalArgumentException("Need at least one player to deal");
        }
        int index = 0;
        while (!isEmpty()) {
            players.get(index % players.size()).addCard(dealCard());
            index++;
        }
    }
}
