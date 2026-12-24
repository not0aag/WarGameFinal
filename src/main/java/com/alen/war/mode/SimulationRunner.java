package com.alen.war.mode;

import com.alen.war.control.AiPersonality;
import com.alen.war.engine.GameResult;
import com.alen.war.engine.Variant;
import com.alen.war.engine.WarGame;
import com.alen.war.engine.WarRules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Headless batch runner used by the statistics lab and CLI {@code --simulate}.
 */
public final class SimulationRunner {

    private SimulationRunner() {}

    public static SimulationReport run(int games, long seed, WarRules rules, List<String> names) {
        if (games < 1) {
            throw new IllegalArgumentException("games must be >= 1");
        }
        List<Integer> rounds = new ArrayList<>();
        Map<String, Integer> winsByPlayer = new LinkedHashMap<>();
        Map<String, Integer> winsBySeat = new LinkedHashMap<>();
        for (String name : names) {
            winsByPlayer.put(name, 0);
        }
        for (int i = 0; i < names.size(); i++) {
            winsBySeat.put("seat-" + (i + 1), 0);
        }
        int draws = 0;
        boolean conserved = true;
        int expected = rules.expectedDeckSize();

        for (int i = 0; i < games; i++) {
            long gameSeed = seed + i * 9973L;
            List<MatchFactory.Seat> seats = new ArrayList<>();
            for (String name : names) {
                seats.add(new MatchFactory.Seat(name, MatchFactory.SeatKind.AI, AiPersonality.STEADY));
            }
            WarGame game = MatchFactory.create("Simulation", rules, gameSeed, seats);
            game.play();
            GameResult result = game.result();
            rounds.add(result.roundsPlayed());
            if (result.cardsInPlay() != expected) {
                conserved = false;
            }
            if (result.winner() == null) {
                draws++;
            } else {
                winsByPlayer.merge(result.winner().getName(), 1, Integer::sum);
                int seat = names.indexOf(result.winner().getName()) + 1;
                winsBySeat.merge("seat-" + seat, 1, Integer::sum);
            }
        }

        int min = rounds.stream().mapToInt(Integer::intValue).min().orElse(0);
        int max = rounds.stream().mapToInt(Integer::intValue).max().orElse(0);
        double avg = rounds.stream().mapToInt(Integer::intValue).average().orElse(0);
        return new SimulationReport(
                games,
                seed,
                avg,
                SimulationReport.median(rounds),
                max,
                min,
                winsByPlayer,
                winsBySeat,
                draws,
                rounds,
                conserved
        );
    }

    public static SimulationReport runClassic(int games, long seed) {
        return run(games, seed, WarRules.classic(), List.of("Aditya", "Alen"));
    }

    public static WarRules rulesFor(Variant variant) {
        return WarRules.forVariant(variant);
    }
}
