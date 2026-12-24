package com.alen.war.model;

/**
 * Standard French suits. Strength is used only when the suit-tiebreaker rule is enabled
 * (clubs lowest, spades highest).
 */
public enum Suit {
    CLUBS("Clubs", "♣", false, 1),
    DIAMONDS("Diamonds", "♦", true, 2),
    HEARTS("Hearts", "♥", true, 3),
    SPADES("Spades", "♠", false, 4);

    private final String displayName;
    private final String symbol;
    private final boolean red;
    private final int strength;

    Suit(String displayName, String symbol, boolean red, int strength) {
        this.displayName = displayName;
        this.symbol = symbol;
        this.red = red;
        this.strength = strength;
    }

    public String displayName() {
        return displayName;
    }

    public String symbol() {
        return symbol;
    }

    public boolean isRed() {
        return red;
    }

    public int strength() {
        return strength;
    }

    public static Suit fromToken(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Suit token is empty");
        }
        String normalized = token.trim().toUpperCase();
        return switch (normalized) {
            case "C", "CLUB", "CLUBS", "♣" -> CLUBS;
            case "D", "DIAMOND", "DIAMONDS", "♦" -> DIAMONDS;
            case "H", "HEART", "HEARTS", "♥" -> HEARTS;
            case "S", "SPADE", "SPADES", "♠" -> SPADES;
            default -> throw new IllegalArgumentException("Unknown suit: " + token);
        };
    }
}
