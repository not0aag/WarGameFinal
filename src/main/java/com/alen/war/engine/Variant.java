package com.alen.war.engine;

/**
 * Playable rule sets. Classic War is fully automatic; War Commander adds abilities;
 * Multi-player supports three or more seats; Double War compares two-card sums;
 * Speed War uses a single face-down card.
 */
public enum Variant {
    CLASSIC("Classic War", "Two players, ace high, three face-down cards on a war."),
    WAR_COMMANDER("War Commander", "Classic War plus Scout, Swap, and Shield abilities."),
    MULTI_PLAYER("Melee War", "Three or more players; tied leaders fight a multi-way war."),
    DOUBLE_WAR("Double War", "Each player commits two cards; the higher sum wins."),
    SPEED_WAR("Speed War", "Classic War with a single face-down card and brisk pacing.");

    private final String displayName;
    private final String description;

    Variant(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    public int defaultFaceDownCards() {
        return this == SPEED_WAR ? 1 : 3;
    }

    public int battleCardsPerPlayer() {
        return this == DOUBLE_WAR ? 2 : 1;
    }

    public boolean usesAbilities() {
        return this == WAR_COMMANDER;
    }

    public int minimumPlayers() {
        return this == MULTI_PLAYER ? 3 : 2;
    }

    public int maximumPlayers() {
        return this == MULTI_PLAYER ? 6 : 2;
    }

    public static Variant fromToken(String token) {
        if (token == null || token.isBlank()) {
            return CLASSIC;
        }
        String normalized = token.trim().toUpperCase().replace('-', '_');
        return switch (normalized) {
            case "CLASSIC", "WAR", "CLASSIC_WAR" -> CLASSIC;
            case "COMMANDER", "WAR_COMMANDER" -> WAR_COMMANDER;
            case "MULTI", "MULTI_PLAYER", "MELEE", "MELEE_WAR" -> MULTI_PLAYER;
            case "DOUBLE", "DOUBLE_WAR" -> DOUBLE_WAR;
            case "SPEED", "SPEED_WAR" -> SPEED_WAR;
            default -> throw new IllegalArgumentException("Unknown variant: " + token);
        };
    }
}
