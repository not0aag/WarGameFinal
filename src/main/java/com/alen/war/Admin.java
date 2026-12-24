package com.alen.war;

import com.alen.war.engine.WarGame;
import com.alen.war.model.Player;

/**
 * Table official that reports card counts. Evolved from the original two-player printer.
 */
public final class Admin {

    private Admin() {}

    public static void printGameStatus(WarGame game) {
        System.out.println("Game Status:");
        for (Player player : game.getPlayers()) {
            System.out.println(player.getName() + " has " + player.getHandSize() + " cards.");
        }
        System.out.println("Cards in play: " + game.cardsInPlay());
    }
}
