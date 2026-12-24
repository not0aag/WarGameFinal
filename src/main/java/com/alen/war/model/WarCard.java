package com.alen.war.model;

import java.util.Objects;

/**
 * A card committed to the current battle, tagged with its owner and whether it is face up.
 * The original project had an empty {@code WarCard} subclass; this version gives it a real role
 * in the war pile so the engine, UI, and replay log can tell face-down cards from battle cards.
 */
public record WarCard(Card card, String ownerName, boolean faceUp) {

    public WarCard {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(ownerName, "ownerName");
    }

    public static WarCard faceUp(Card card, String ownerName) {
        return new WarCard(card, ownerName, true);
    }

    public static WarCard faceDown(Card card, String ownerName) {
        return new WarCard(card, ownerName, false);
    }
}
