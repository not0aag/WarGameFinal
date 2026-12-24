package com.alen.war;

import com.alen.war.engine.CollectOrder;
import com.alen.war.engine.EndReason;
import com.alen.war.engine.GameResult;
import com.alen.war.engine.InsufficientCardsPolicy;
import com.alen.war.engine.WarEvent;
import com.alen.war.engine.WarGame;
import com.alen.war.engine.WarRules;
import com.alen.war.model.Card;
import com.alen.war.model.Rank;
import com.alen.war.model.Suit;
import com.alen.war.model.WarPlayer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WarGameRulesTest {

    @Test
    void higherCardWinsTheRound() {
        WarGame game = rigged(
                List.of(card(Suit.SPADES, Rank.KING), card(Suit.CLUBS, Rank.TWO)),
                List.of(card(Suit.HEARTS, Rank.THREE), card(Suit.DIAMONDS, Rank.FOUR))
        );
        game.playRound();
        assertEquals(3, game.getPlayer1().getHandSize());
        assertEquals(1, game.getPlayer2().getHandSize());
        assertEquals(4, game.cardsInPlay());
    }

    @Test
    void tiedWarKeepsPileAndAwardsItToWarWinner() {
        // Opening 7s tie. Each burns 2,3,4 then flips 9 vs 8. Player 1 wins the whole pile.
        WarGame game = rigged(
                List.of(
                        card(Suit.SPADES, Rank.SEVEN),
                        card(Suit.CLUBS, Rank.TWO),
                        card(Suit.CLUBS, Rank.THREE),
                        card(Suit.CLUBS, Rank.FOUR),
                        card(Suit.SPADES, Rank.NINE),
                        card(Suit.SPADES, Rank.ACE)
                ),
                List.of(
                        card(Suit.HEARTS, Rank.SEVEN),
                        card(Suit.DIAMONDS, Rank.FIVE),
                        card(Suit.DIAMONDS, Rank.SIX),
                        card(Suit.DIAMONDS, Rank.EIGHT),
                        card(Suit.HEARTS, Rank.EIGHT),
                        card(Suit.HEARTS, Rank.KING)
                )
        );
        AtomicInteger wars = new AtomicInteger();
        game.addListener(event -> {
            if (event instanceof WarEvent.WarDeclared) {
                wars.incrementAndGet();
            }
        });
        game.playRound();
        assertEquals(1, wars.get());
        assertEquals(12, game.cardsInPlay());
        assertEquals(11, game.getPlayer1().getHandSize());
        assertEquals(1, game.getPlayer2().getHandSize());
    }

    @Test
    void recursiveTiedWarPreservesEveryCard() {
        WarGame game = rigged(
                List.of(
                        card(Suit.SPADES, Rank.SEVEN),
                        card(Suit.CLUBS, Rank.TWO), card(Suit.CLUBS, Rank.THREE), card(Suit.CLUBS, Rank.FOUR),
                        card(Suit.SPADES, Rank.NINE),
                        card(Suit.DIAMONDS, Rank.TWO), card(Suit.DIAMONDS, Rank.THREE), card(Suit.DIAMONDS, Rank.FOUR),
                        card(Suit.SPADES, Rank.KING),
                        card(Suit.SPADES, Rank.ACE)
                ),
                List.of(
                        card(Suit.HEARTS, Rank.SEVEN),
                        card(Suit.HEARTS, Rank.FIVE), card(Suit.HEARTS, Rank.SIX), card(Suit.HEARTS, Rank.EIGHT),
                        card(Suit.HEARTS, Rank.NINE),
                        card(Suit.CLUBS, Rank.FIVE), card(Suit.CLUBS, Rank.SIX), card(Suit.CLUBS, Rank.EIGHT),
                        card(Suit.HEARTS, Rank.KING),
                        card(Suit.HEARTS, Rank.QUEEN)
                )
        );
        AtomicInteger wars = new AtomicInteger();
        game.addListener(event -> {
            if (event instanceof WarEvent.WarDeclared) {
                wars.incrementAndGet();
            }
        });
        game.playRound();
        // 7s tie, then 9s tie, then kings tie; ace finally beats queen.
        assertEquals(3, wars.get());
        assertEquals(20, game.cardsInPlay());
        assertEquals(20, game.getPlayer1().getHandSize());
        assertEquals(0, game.getPlayer2().getHandSize());
    }

    @Test
    void playerWithTooFewCardsDoesNotCrashOrDropCards() {
        WarRules rules = new WarRules.Builder()
                .collectOrder(CollectOrder.AS_WON)
                .insufficientPolicy(InsufficientCardsPolicy.LAST_CARD_FACE_UP)
                .detectLoops(false)
                .build();
        WarPlayer p1 = new WarPlayer("Short");
        WarPlayer p2 = new WarPlayer("Long");
        p1.addCard(card(Suit.SPADES, Rank.SEVEN));
        p1.addCard(card(Suit.SPADES, Rank.TWO));
        p2.addCard(card(Suit.HEARTS, Rank.SEVEN));
        p2.addCard(card(Suit.HEARTS, Rank.THREE));
        p2.addCard(card(Suit.HEARTS, Rank.FOUR));
        p2.addCard(card(Suit.HEARTS, Rank.FIVE));
        p2.addCard(card(Suit.HEARTS, Rank.KING));
        WarGame game = new WarGame("low-cards", rules, new Random(1));
        game.addPlayer(p1);
        game.addPlayer(p2);
        game.usePreparedHands();
        game.playRound();
        assertEquals(7, game.cardsInPlay());
        assertTrue(p1.getHandSize() + p2.getHandSize() == 7);
    }

    @Test
    void emptyHandDuringWarDoesNotThrow() {
        WarRules rules = new WarRules.Builder()
                .collectOrder(CollectOrder.AS_WON)
                .detectLoops(false)
                .build();
        WarPlayer p1 = new WarPlayer("Last");
        WarPlayer p2 = new WarPlayer("Full");
        p1.addCard(card(Suit.SPADES, Rank.ACE));
        p2.addCard(card(Suit.HEARTS, Rank.ACE));
        p2.addCard(card(Suit.HEARTS, Rank.TWO));
        p2.addCard(card(Suit.HEARTS, Rank.THREE));
        p2.addCard(card(Suit.HEARTS, Rank.FOUR));
        p2.addCard(card(Suit.HEARTS, Rank.FIVE));
        WarGame game = new WarGame("empty-war", rules, new Random(1));
        game.addPlayer(p1);
        game.addPlayer(p2);
        game.usePreparedHands();
        game.play();
        assertNotNull(game.result());
        assertEquals(6, game.result().cardsInPlay());
        assertEquals("Full", game.result().winnerName());
    }

    @Test
    void fullGameConserves52CardsAndTerminates() {
        WarRules rules = new WarRules.Builder().maxRounds(10_000).detectLoops(true).build();
        WarGame game = new WarGame("full", rules, new Random(12345));
        game.addPlayer(new WarPlayer("Aditya"));
        game.addPlayer(new WarPlayer("Alen"));
        game.addListener(event -> assertEquals(52, game.cardsInPlay()));
        game.play();
        GameResult result = game.result();
        assertNotNull(result);
        assertEquals(52, result.cardsInPlay());
        assertTrue(result.roundsPlayed() <= 10_000);
        assertTrue(result.reason() == EndReason.LAST_PLAYER_STANDING
                || result.reason() == EndReason.MAX_ROUNDS_TIEBREAK
                || result.reason() == EndReason.LOOP_TIEBREAK
                || result.reason() == EndReason.DRAW);
    }

    @Test
    void maxRoundsForcesTermination() {
        WarRules rules = new WarRules.Builder().maxRounds(25).detectLoops(false).build();
        WarGame game = new WarGame("capped", rules, new Random(3));
        game.addPlayer(new WarPlayer("A"));
        game.addPlayer(new WarPlayer("B"));
        game.play();
        assertTrue(game.result().roundsPlayed() <= 25);
        assertEquals(52, game.result().cardsInPlay());
    }

    @Test
    void warHandNeverRemovesMoreCardsThanHeld() {
        WarPlayer player = new WarPlayer("Alen");
        player.addCard(card(Suit.CLUBS, Rank.TWO));
        player.addCard(card(Suit.CLUBS, Rank.THREE));
        List<Card> drawn = player.warHand(3);
        assertEquals(2, drawn.size());
        assertEquals(0, player.getHandSize());
    }

    private static WarGame rigged(List<Card> left, List<Card> right) {
        WarRules rules = new WarRules.Builder()
                .collectOrder(CollectOrder.AS_WON)
                .detectLoops(false)
                .maxRounds(100)
                .build();
        WarPlayer p1 = new WarPlayer("Aditya");
        WarPlayer p2 = new WarPlayer("Alen");
        left.forEach(p1::addCard);
        right.forEach(p2::addCard);
        WarGame game = new WarGame("rigged", rules, new Random(1));
        game.addPlayer(p1);
        game.addPlayer(p2);
        game.usePreparedHands();
        return game;
    }

    private static Card card(Suit suit, Rank rank) {
        return new Card(suit, rank);
    }
}
