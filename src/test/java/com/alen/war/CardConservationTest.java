package com.alen.war;

import com.alen.war.engine.Variant;
import com.alen.war.engine.WarGame;
import com.alen.war.engine.WarRules;
import com.alen.war.model.Card;
import com.alen.war.model.Player;
import com.alen.war.model.WarPlayer;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardConservationTest {

    @Test
    void everyClassicRoundKeeps52UniqueCards() {
        WarGame game = new WarGame("conserve", WarRules.classic().toBuilder().maxRounds(1500).build(), new Random(2024));
        game.addPlayer(new WarPlayer("Aditya"));
        game.addPlayer(new WarPlayer("Alen"));
        game.setup();
        assertEquals(52, uniqueCards(game));
        int guard = 0;
        while (!game.isFinished() && guard++ < 1500) {
            game.playRound();
            assertEquals(52, game.cardsInPlay());
            assertEquals(52, uniqueCards(game));
        }
        assertTrue(game.isFinished());
        assertEquals(52, uniqueCards(game));
    }

    @Test
    void meleeDealUsesTheWholeDeck() {
        WarRules rules = WarRules.forVariant(Variant.MULTI_PLAYER);
        WarGame game = new WarGame("melee-deal", rules, new Random(5));
        game.addPlayer(new WarPlayer("A"));
        game.addPlayer(new WarPlayer("B"));
        game.addPlayer(new WarPlayer("C"));
        game.setup();
        assertEquals(52, game.cardsInPlay());
        assertEquals(52, uniqueCards(game));
    }

    private static int uniqueCards(WarGame game) {
        Set<Card> unique = new HashSet<>();
        int total = 0;
        for (Player player : game.getPlayers()) {
            unique.addAll(player.snapshotHand());
            total += player.getHandSize();
        }
        assertEquals(total, unique.size());
        return unique.size();
    }
}
