package com.alen.war.stats;

public enum Achievement {
    FIRST_BLOOD("First Blood", "Win your first match."),
    WAR_HERO("War Hero", "Win a war that chained three or more ties."),
    MARATHON("Marathon", "Finish a match that lasted 500 or more rounds."),
    CAMPAIGN_CHAMPION("Campaign Champion", "Clear every campaign opponent."),
    TOURNAMENT_VICTOR("Tournament Victor", "Win a tournament bracket."),
    SIMULATIONIST("Simulationist", "Run a statistics lab of 100 or more games."),
    COMMANDER("Commander", "Win a War Commander match."),
    MELEE("Melee", "Win a multi-player match.");

    private final String title;
    private final String description;

    Achievement(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }
}
