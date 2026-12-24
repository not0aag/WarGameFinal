package com.alen.war;

import com.alen.war.model.Card;
import com.alen.war.model.GroupOfCards;
import com.alen.war.model.Rank;
import com.alen.war.model.WarPlayer;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckTest {

    @Test
    void standardDeckHas52UniqueCards() {
        GroupOfCards deck = GroupOfCards.orderedDeck(Rank.TWO);
        assertEquals(52, deck.size());
        assertTrue(deck.hasUniqueCards());
        Set<Card> unique = new HashSet<>(deck.cards());
        assertEquals(52, unique.size());
    }

    @Test
    void seededShuffleIsDeterministic() {
        GroupOfCards a = GroupOfCards.standardShuffled(new Random(42));
        GroupOfCards b = GroupOfCards.standardShuffled(new Random(42));
        GroupOfCards c = GroupOfCards.standardShuffled(new Random(99));
        assertEquals(a.cards(), b.cards());
        assertNotEquals(a.cards(), c.cards());
    }

    @Test
    void dealSplitsEvenlyBetweenTwoPlayers() {
        GroupOfCards deck = GroupOfCards.standardShuffled(new Random(1));
        WarPlayer p1 = new WarPlayer("Aditya");
        WarPlayer p2 = new WarPlayer("Alen");
        deck.deal(List.of(p1, p2));
        assertEquals(26, p1.getHandSize());
        assertEquals(26, p2.getHandSize());
        assertTrue(deck.isEmpty());
    }

    @Test
    void shorterDeckUsesRanksFromLowest() {
        GroupOfCards deck = GroupOfCards.orderedDeck(Rank.TEN);
        assertEquals(20, deck.size());
    }
}
