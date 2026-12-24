package com.alen.war.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Shared skeleton for a table game: a name, a roster of players, and the two original
 * abstract operations {@link #play()} and {@link #determineWinner()}.
 */
public abstract class Games {

    protected final List<Player> players;
    private final String name;

    protected Games(String name) {
        this.name = Objects.requireNonNull(name, "name");
        this.players = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public void addPlayer(Player player) {
        players.add(Objects.requireNonNull(player, "player"));
    }

    public List<Player> getPlayers() {
        return Collections.unmodifiableList(players);
    }

    public int totalCardsInHands() {
        int total = 0;
        for (Player player : players) {
            total += player.getHandSize();
        }
        return total;
    }

    public abstract void play();

    public abstract Player determineWinner();
}
