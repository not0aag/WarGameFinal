package com.alen.war.engine;

import com.alen.war.model.Card;
import com.alen.war.model.WarCard;

import java.util.List;
import java.util.Map;

/**
 * Events emitted by {@link WarGame} so the terminal UI, Swing GUI, stats, replay log,
 * and tests can all observe the same engine.
 */
public sealed interface WarEvent {

    record GameStarted(String gameName, List<String> playerNames, int deckSize, Variant variant) implements WarEvent {}

    record RoundStarted(int roundNumber, Map<String, Integer> handSizes) implements WarEvent {}

    record AbilityUsed(String playerName, Ability ability, String detail) implements WarEvent {}

    record CardsPlayed(int roundNumber, List<WarCard> faceUpCards) implements WarEvent {}

    record WarDeclared(int roundNumber, int depth, List<String> combatants) implements WarEvent {}

    record WarCardsPlayed(int roundNumber, int depth, List<WarCard> cards) implements WarEvent {}

    record RoundWon(int roundNumber, String winnerName, int pileSize, boolean afterWar) implements WarEvent {}

    record RoundVoided(int roundNumber, String shieldedBy) implements WarEvent {}

    record PlayerEliminated(String playerName) implements WarEvent {}

    record GameOver(GameResult result) implements WarEvent {}

    record Info(String message) implements WarEvent {}

    static String formatCards(List<Card> cards) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(cards.get(i));
        }
        return sb.toString();
    }
}
