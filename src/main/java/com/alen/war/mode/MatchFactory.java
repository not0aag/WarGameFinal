package com.alen.war.mode;

import com.alen.war.control.AiController;
import com.alen.war.control.AiPersonality;
import com.alen.war.control.PassiveController;
import com.alen.war.control.PlayerController;
import com.alen.war.engine.WarGame;
import com.alen.war.engine.WarRules;
import com.alen.war.model.WarPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Builds configured matches for every game mode.
 */
public final class MatchFactory {

    private MatchFactory() {}

    public static WarGame create(
            String gameName,
            WarRules rules,
            long seed,
            List<Seat> seats
    ) {
        Random random = new Random(seed);
        WarGame game = new WarGame(gameName, rules, random);
        for (Seat seat : seats) {
            WarPlayer player = new WarPlayer(seat.name);
            game.addPlayer(player);
            game.setController(player, seat.controller(random));
        }
        return game;
    }

    public static List<Seat> twoPlayer(String left, SeatKind leftKind, AiPersonality leftAi,
                                       String right, SeatKind rightKind, AiPersonality rightAi) {
        List<Seat> seats = new ArrayList<>();
        seats.add(new Seat(left, leftKind, leftAi));
        seats.add(new Seat(right, rightKind, rightAi));
        return seats;
    }

    public enum SeatKind {
        HUMAN, AI, PASSIVE
    }

    public record Seat(String name, SeatKind kind, AiPersonality personality) {
        PlayerController controller(Random random) {
            return switch (kind) {
                case HUMAN -> new PassiveController(name, true);
                case AI -> new AiController(name, personality == null ? AiPersonality.STEADY : personality, random);
                case PASSIVE -> new PassiveController(name, false);
            };
        }
    }
}
