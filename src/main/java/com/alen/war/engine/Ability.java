package com.alen.war.engine;

/**
 * One-time War Commander actions a player may deploy before a battle.
 */
public enum Ability {
    NONE("None", "Play the battle normally."),
    SCOUT("Scout", "Peek at the opponent's upcoming battle card."),
    SWAP("Swap", "Exchange your top card with a stronger card from the top of your hand."),
    SHIELD("Shield", "If you would lose this battle, every committed card returns to its owner.");

    private final String displayName;
    private final String description;

    Ability(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }
}
