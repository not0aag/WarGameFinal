package com.alen.war.engine;

import com.alen.war.model.Player;

import java.util.List;
import java.util.Map;

/**
 * Final outcome of a completed match.
 */
public record GameResult(
        Player winner,
        EndReason reason,
        int roundsPlayed,
        int warsFought,
        int deepestWar,
        int cardsInPlay,
        Map<String, Integer> finalCounts,
        List<String> log
) {
    public boolean hasWinner() {
        return winner != null;
    }

    public String winnerName() {
        return winner == null ? "Draw" : winner.getName();
    }
}
