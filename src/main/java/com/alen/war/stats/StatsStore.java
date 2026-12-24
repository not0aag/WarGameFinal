package com.alen.war.stats;

import com.alen.war.util.SimpleJson;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON persistence in {@code ~/.war-grand-tournament/stats.json}.
 */
public final class StatsStore {

    private final Path file;
    private LifetimeStats stats;

    public StatsStore() {
        this(defaultPath());
    }

    public StatsStore(Path file) {
        this.file = file;
        this.stats = load();
    }

    public static Path defaultPath() {
        String home = System.getProperty("user.home", ".");
        return Path.of(home, ".war-grand-tournament", "stats.json");
    }

    public LifetimeStats stats() {
        return stats;
    }

    public Path file() {
        return file;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, SimpleJson.stringify(toMap(stats)), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save stats to " + file, e);
        }
    }

    public LifetimeStats load() {
        if (!Files.isRegularFile(file)) {
            return new LifetimeStats();
        }
        try {
            String json = Files.readString(file, StandardCharsets.UTF_8);
            return fromMap(SimpleJson.parseObject(json));
        } catch (Exception e) {
            return new LifetimeStats();
        }
    }

    public static Map<String, Object> toMap(LifetimeStats stats) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("gamesPlayed", stats.gamesPlayed);
        map.put("gamesWon", stats.gamesWon);
        map.put("gamesLost", stats.gamesLost);
        map.put("warsWon", stats.warsWon);
        map.put("warsFought", stats.warsFought);
        map.put("longestGame", stats.longestGame);
        map.put("biggestWar", stats.biggestWar);
        map.put("campaignWins", stats.campaignWins);
        map.put("campaignStage", stats.campaignStage);
        map.put("tournamentsWon", stats.tournamentsWon);
        map.put("achievements", new ArrayList<>(stats.achievements));
        return map;
    }

    public static LifetimeStats fromMap(Map<String, Object> map) {
        LifetimeStats stats = new LifetimeStats();
        stats.gamesPlayed = intVal(map.get("gamesPlayed"));
        stats.gamesWon = intVal(map.get("gamesWon"));
        stats.gamesLost = intVal(map.get("gamesLost"));
        stats.warsWon = intVal(map.get("warsWon"));
        stats.warsFought = intVal(map.get("warsFought"));
        stats.longestGame = intVal(map.get("longestGame"));
        stats.biggestWar = intVal(map.get("biggestWar"));
        stats.campaignWins = intVal(map.get("campaignWins"));
        stats.campaignStage = intVal(map.get("campaignStage"));
        stats.tournamentsWon = intVal(map.get("tournamentsWon"));
        Object achievements = map.get("achievements");
        if (achievements instanceof List<?> list) {
            for (Object item : list) {
                stats.achievements.add(String.valueOf(item));
            }
        }
        return stats;
    }

    private static int intVal(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return 0;
    }
}
