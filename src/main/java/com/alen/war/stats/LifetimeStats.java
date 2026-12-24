package com.alen.war.stats;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Mutable lifetime totals persisted between runs.
 */
public final class LifetimeStats {

    public int gamesPlayed;
    public int gamesWon;
    public int gamesLost;
    public int warsWon;
    public int warsFought;
    public int longestGame;
    public int biggestWar;
    public int campaignWins;
    public int campaignStage;
    public int tournamentsWon;
    public final Set<String> achievements = new LinkedHashSet<>();

    public void recordGame(boolean won, int rounds, int wars, int deepestWar, int warsWonThisGame) {
        gamesPlayed++;
        if (won) {
            gamesWon++;
        } else {
            gamesLost++;
        }
        warsFought += wars;
        warsWon += warsWonThisGame;
        longestGame = Math.max(longestGame, rounds);
        biggestWar = Math.max(biggestWar, deepestWar);
        if (won) {
            unlock(Achievement.FIRST_BLOOD);
        }
        if (deepestWar >= 3) {
            unlock(Achievement.WAR_HERO);
        }
        if (rounds >= 500) {
            unlock(Achievement.MARATHON);
        }
    }

    public void unlock(Achievement achievement) {
        achievements.add(achievement.name());
    }

    public boolean has(Achievement achievement) {
        return achievements.contains(achievement.name());
    }
}
