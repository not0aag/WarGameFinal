package com.alen.war.model;

/**
 * Card ranks from two through ace. Face cards display as J, Q, K, A rather than 11–14.
 */
public enum Rank {
    TWO(2, "2", "Two"),
    THREE(3, "3", "Three"),
    FOUR(4, "4", "Four"),
    FIVE(5, "5", "Five"),
    SIX(6, "6", "Six"),
    SEVEN(7, "7", "Seven"),
    EIGHT(8, "8", "Eight"),
    NINE(9, "9", "Nine"),
    TEN(10, "10", "Ten"),
    JACK(11, "J", "Jack"),
    QUEEN(12, "Q", "Queen"),
    KING(13, "K", "King"),
    ACE(14, "A", "Ace");

    private final int value;
    private final String label;
    private final String displayName;

    Rank(int value, String label, String displayName) {
        this.value = value;
        this.label = label;
        this.displayName = displayName;
    }

    public int value() {
        return value;
    }

    public String label() {
        return label;
    }

    public String displayName() {
        return displayName;
    }

    /**
     * Battle strength. When aces are low, an ace counts as 1.
     */
    public int battleValue(boolean acesHigh) {
        if (!acesHigh && this == ACE) {
            return 1;
        }
        return value;
    }

    public static Rank fromValue(int value) {
        for (Rank rank : values()) {
            if (rank.value == value) {
                return rank;
            }
        }
        throw new IllegalArgumentException("No rank for value " + value);
    }

    public static Rank fromLabel(String label) {
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("Rank label is empty");
        }
        String normalized = label.trim().toUpperCase();
        return switch (normalized) {
            case "2", "TWO" -> TWO;
            case "3", "THREE" -> THREE;
            case "4", "FOUR" -> FOUR;
            case "5", "FIVE" -> FIVE;
            case "6", "SIX" -> SIX;
            case "7", "SEVEN" -> SEVEN;
            case "8", "EIGHT" -> EIGHT;
            case "9", "NINE" -> NINE;
            case "10", "T", "TEN" -> TEN;
            case "J", "11", "JACK" -> JACK;
            case "Q", "12", "QUEEN" -> QUEEN;
            case "K", "13", "KING" -> KING;
            case "A", "14", "ACE" -> ACE;
            default -> throw new IllegalArgumentException("Unknown rank: " + label);
        };
    }
}
