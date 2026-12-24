package com.alen.war.control;

/**
 * AI styles. Classic War has no decisions, so personalities mainly affect War Commander
 * and how the spectator UI describes the opponent. Campaign difficulty rises down the list.
 */
public enum AiPersonality {
    STEADY("Steady", "Plays the percentages and rarely spends an ability."),
    GAMBLER("Gambler", "Burns abilities early and shields whenever a battle looks lost."),
    STRATEGIST("Strategist", "Scouts, swaps off weak cards, and saves Shield for high-stakes rounds.");

    private final String displayName;
    private final String description;

    AiPersonality(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    public static AiPersonality fromToken(String token) {
        if (token == null || token.isBlank()) {
            return STEADY;
        }
        return switch (token.trim().toUpperCase()) {
            case "STEADY", "EASY" -> STEADY;
            case "GAMBLER", "MEDIUM" -> GAMBLER;
            case "STRATEGIST", "HARD" -> STRATEGIST;
            default -> throw new IllegalArgumentException("Unknown personality: " + token);
        };
    }
}
