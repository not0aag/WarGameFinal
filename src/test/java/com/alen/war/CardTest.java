package com.alen.war;

import com.alen.war.model.Card;
import com.alen.war.model.Rank;
import com.alen.war.model.Suit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardTest {

    @Test
    void faceCardsUseLetterLabels() {
        assertEquals("J", Rank.JACK.label());
        assertEquals("Q", Rank.QUEEN.label());
        assertEquals("K", Rank.KING.label());
        assertEquals("A", Rank.ACE.label());
        assertEquals("J of Hearts", new Card(Suit.HEARTS, Rank.JACK).toString());
        assertEquals("A of Spades", new Card(Suit.SPADES, Rank.ACE).toString());
    }

    @Test
    void aceHighByDefaultAndLowWhenConfigured() {
        Card ace = new Card(Suit.SPADES, Rank.ACE);
        Card king = new Card(Suit.HEARTS, Rank.KING);
        assertTrue(ace.compareBattle(king, true, false) > 0);
        assertTrue(ace.compareBattle(king, false, false) < 0);
        assertEquals(1, Rank.ACE.battleValue(false));
        assertEquals(14, Rank.ACE.battleValue(true));
    }

    @Test
    void suitTiebreakerOrdersSpadesHighest() {
        Card hearts = new Card(Suit.HEARTS, Rank.TEN);
        Card spades = new Card(Suit.SPADES, Rank.TEN);
        assertEquals(0, hearts.compareBattle(spades, true, false));
        assertTrue(spades.compareBattle(hearts, true, true) > 0);
    }

    @Test
    void comparableOrdersByRankThenSuit() {
        Card twoClubs = new Card(Suit.CLUBS, Rank.TWO);
        Card twoSpades = new Card(Suit.SPADES, Rank.TWO);
        Card threeClubs = new Card(Suit.CLUBS, Rank.THREE);
        assertTrue(twoClubs.compareTo(twoSpades) < 0);
        assertTrue(twoSpades.compareTo(threeClubs) < 0);
    }
}
