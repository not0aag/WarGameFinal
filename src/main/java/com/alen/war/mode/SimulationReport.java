package com.alen.war.mode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregate results from a seeded batch of AI matches.
 */
public final class SimulationReport {

    public final int games;
    public final long seed;
    public final double averageRounds;
    public final int medianRounds;
    public final int maxRounds;
    public final int minRounds;
    public final Map<String, Integer> winsByPlayer;
    public final Map<String, Integer> winsBySeat;
    public final int draws;
    public final List<Integer> roundSamples;
    public final boolean cardsConserved;

    public SimulationReport(
            int games,
            long seed,
            double averageRounds,
            int medianRounds,
            int maxRounds,
            int minRounds,
            Map<String, Integer> winsByPlayer,
            Map<String, Integer> winsBySeat,
            int draws,
            List<Integer> roundSamples,
            boolean cardsConserved
    ) {
        this.games = games;
        this.seed = seed;
        this.averageRounds = averageRounds;
        this.medianRounds = medianRounds;
        this.maxRounds = maxRounds;
        this.minRounds = minRounds;
        this.winsByPlayer = winsByPlayer;
        this.winsBySeat = winsBySeat;
        this.draws = draws;
        this.roundSamples = roundSamples;
        this.cardsConserved = cardsConserved;
    }

    public String asciiHistogram(int buckets) {
        if (roundSamples.isEmpty()) {
            return "(no games)";
        }
        int min = minRounds;
        int max = Math.max(maxRounds, min + 1);
        int width = Math.max(1, (max - min) / Math.max(1, buckets));
        int[] counts = new int[buckets];
        for (int rounds : roundSamples) {
            int idx = Math.min(buckets - 1, (rounds - min) / width);
            counts[idx]++;
        }
        int peak = 1;
        for (int count : counts) {
            peak = Math.max(peak, count);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < buckets; i++) {
            int from = min + i * width;
            int to = i == buckets - 1 ? max : from + width - 1;
            int bar = (int) Math.round(24.0 * counts[i] / peak);
            sb.append(String.format("%5d-%-5d | ", from, to));
            sb.append("#".repeat(Math.max(0, bar)));
            sb.append(" ").append(counts[i]).append('\n');
        }
        return sb.toString();
    }

    public static int median(List<Integer> values) {
        if (values.isEmpty()) {
            return 0;
        }
        List<Integer> copy = new ArrayList<>(values);
        Collections.sort(copy);
        int mid = copy.size() / 2;
        if (copy.size() % 2 == 0) {
            return (copy.get(mid - 1) + copy.get(mid)) / 2;
        }
        return copy.get(mid);
    }

    public static Map<String, Integer> emptyWins() {
        return new LinkedHashMap<>();
    }
}
