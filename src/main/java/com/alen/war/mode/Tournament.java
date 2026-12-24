package com.alen.war.mode;

import com.alen.war.control.AiPersonality;
import com.alen.war.engine.GameResult;
import com.alen.war.engine.WarRules;
import com.alen.war.engine.WarGame;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Single-elimination bracket for 4, 8, or 16 entrants. A human may occupy one seat;
 * remaining seats are filled with rotating AI personalities.
 */
public final class Tournament {

    public record Entrant(String name, boolean human, AiPersonality personality) {}

    public record MatchResult(Entrant left, Entrant right, Entrant winner, int rounds) {}

    private final List<Entrant> entrants;
    private final WarRules rules;
    private final long seed;
    private final List<MatchResult> history = new ArrayList<>();

    public Tournament(List<Entrant> entrants, WarRules rules, long seed) {
        if (entrants.size() != 4 && entrants.size() != 8 && entrants.size() != 16) {
            throw new IllegalArgumentException("Tournament size must be 4, 8, or 16");
        }
        this.entrants = List.copyOf(entrants);
        this.rules = rules;
        this.seed = seed;
    }

    public static List<Entrant> seedEntrants(int size, String humanName, Random random) {
        List<Entrant> list = new ArrayList<>();
        if (humanName != null && !humanName.isBlank()) {
            list.add(new Entrant(humanName, true, null));
        }
        String[] names = {
                "Riley", "Sam", "Gina", "Sage", "Nova", "Pike", "Vera", "Quinn",
                "Ash", "Blair", "Cruz", "Drew", "Eden", "Flynn", "Gray", "Hale"
        };
        AiPersonality[] personalities = AiPersonality.values();
        int i = 0;
        while (list.size() < size) {
            String name = names[i % names.length];
            if (list.stream().noneMatch(e -> e.name().equals(name))) {
                list.add(new Entrant(name, false, personalities[i % personalities.length]));
            }
            i++;
        }
        // Keep a stable seed-based shuffle of AI seats while leaving a human first if present.
        if (humanName == null || humanName.isBlank()) {
            java.util.Collections.shuffle(list, random);
        }
        return list;
    }

    public List<Entrant> entrants() {
        return entrants;
    }

    public List<MatchResult> history() {
        return List.copyOf(history);
    }

    /**
     * Plays the bracket. Human matches are resolved by {@code humanMatch}, which should
     * run an interactive game and return the winner's name.
     */
    public Entrant play(HumanMatch humanMatch) {
        List<Entrant> round = new ArrayList<>(entrants);
        int matchIndex = 0;
        while (round.size() > 1) {
            List<Entrant> next = new ArrayList<>();
            for (int i = 0; i < round.size(); i += 2) {
                Entrant left = round.get(i);
                Entrant right = round.get(i + 1);
                Entrant winner;
                int rounds;
                if (left.human() || right.human()) {
                    winner = humanMatch.play(left, right);
                    rounds = 0;
                } else {
                    long gameSeed = seed + (++matchIndex) * 104729L;
                    List<MatchFactory.Seat> seats = List.of(
                            new MatchFactory.Seat(left.name(), MatchFactory.SeatKind.AI, left.personality()),
                            new MatchFactory.Seat(right.name(), MatchFactory.SeatKind.AI, right.personality())
                    );
                    WarGame game = MatchFactory.create("Tournament", rules, gameSeed, seats);
                    game.play();
                    GameResult result = game.result();
                    rounds = result.roundsPlayed();
                    String winnerName = result.winner() == null ? left.name() : result.winner().getName();
                    winner = winnerName.equals(right.name()) ? right : left;
                }
                history.add(new MatchResult(left, right, winner, rounds));
                next.add(winner);
            }
            round = next;
        }
        return round.get(0);
    }

    @FunctionalInterface
    public interface HumanMatch {
        Entrant play(Entrant left, Entrant right);
    }
}
