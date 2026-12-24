package com.alen.war.mode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Saves and loads a text event log so a finished match can be replayed.
 */
public final class ReplayStore {

    private ReplayStore() {}

    public static Path defaultDir() {
        return Path.of(System.getProperty("user.home", "."), ".war-grand-tournament", "replays");
    }

    public static Path save(String title, List<String> log) {
        try {
            Path dir = defaultDir();
            Files.createDirectories(dir);
            String safe = title.replaceAll("[^a-zA-Z0-9-_]+", "_");
            Path file = dir.resolve(safe + "-" + System.currentTimeMillis() + ".replay");
            Files.write(file, log, StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            throw new IllegalStateException("Could not save replay", e);
        }
    }

    public static List<String> load(Path file) {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read replay " + file, e);
        }
    }

    public static Path latest() {
        try {
            Path dir = defaultDir();
            if (!Files.isDirectory(dir)) {
                return null;
            }
            try (var stream = Files.list(dir)) {
                return stream
                        .filter(p -> p.getFileName().toString().endsWith(".replay"))
                        .max(Path::compareTo)
                        .orElse(null);
            }
        } catch (IOException e) {
            return null;
        }
    }
}
