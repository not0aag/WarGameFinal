package com.alen.war.model;

import com.alen.war.engine.CollectOrder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * A named participant holding a queue of cards. The original abstract {@code play()} hook
 * remains: subclasses decide how the next battle card is produced.
 */
public abstract class Player {

    private final String name;
    private final Deque<Card> hand;

    protected Player(String name) {
        this.name = Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Player name must not be blank");
        }
        this.hand = new ArrayDeque<>();
    }

    public String getName() {
        return name;
    }

    public int getHandSize() {
        return hand.size();
    }

    public boolean hasCards() {
        return !hand.isEmpty();
    }

    public void addCard(Card card) {
        hand.addLast(Objects.requireNonNull(card, "card"));
    }

    /**
     * Plays the top card, or {@code null} if the hand is empty.
     */
    public Card playCard() {
        return hand.pollFirst();
    }

    public Card peekTop() {
        return hand.peekFirst();
    }

    public List<Card> snapshotHand() {
        return List.copyOf(hand);
    }

    public void collectCards(List<Card> cards) {
        collectCards(cards, CollectOrder.AS_WON, null);
    }

    public void collectCards(List<Card> cards, CollectOrder order, Random random) {
        if (cards == null || cards.isEmpty()) {
            return;
        }
        List<Card> incoming = new ArrayList<>(cards);
        if (order == CollectOrder.SHUFFLED) {
            if (random == null) {
                throw new IllegalArgumentException("Shuffled collect order requires a Random");
            }
            Collections.shuffle(incoming, random);
        }
        for (Card card : incoming) {
            addCard(card);
        }
    }

    /**
     * Moves the top card to a random deeper position, or swaps with a chosen offset.
     * Used by the War Commander Swap ability. Does nothing when fewer than two cards remain.
     */
    public boolean swapTopWith(int offsetFromTop) {
        if (hand.size() < 2) {
            return false;
        }
        int offset = Math.max(1, Math.min(offsetFromTop, hand.size() - 1));
        List<Card> list = new ArrayList<>(hand);
        Card top = list.get(0);
        list.set(0, list.get(offset));
        list.set(offset, top);
        hand.clear();
        hand.addAll(list);
        return true;
    }

    public void clearHand() {
        hand.clear();
    }

    /**
     * Produce the next card this player contributes to a battle.
     */
    public abstract Card play();

    @Override
    public String toString() {
        return name;
    }
}
