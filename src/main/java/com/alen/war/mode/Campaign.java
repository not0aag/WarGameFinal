package com.alen.war.mode;

import com.alen.war.control.AiPersonality;
import com.alen.war.engine.Variant;
import com.alen.war.engine.WarRules;

import java.util.List;

/**
 * Five-rung ladder. Winning unlocks the next opponent.
 */
public final class Campaign {

    public record Opponent(String name, AiPersonality personality, Variant variant, String blurb) {}

    public static final List<Opponent> LADDER = List.of(
            new Opponent("Riley the Recruit", AiPersonality.STEADY, Variant.CLASSIC,
                    "A patient first opponent who never spends an ability."),
            new Opponent("Sam Steady", AiPersonality.STEADY, Variant.SPEED_WAR,
                    "Speeds the table up with single-card wars."),
            new Opponent("Gina Gambler", AiPersonality.GAMBLER, Variant.WAR_COMMANDER,
                    "Burns Scout and Shield whenever the pot looks juicy."),
            new Opponent("Sage Strategist", AiPersonality.STRATEGIST, Variant.WAR_COMMANDER,
                    "Peeks, swaps, and saves Shield for losing high cards."),
            new Opponent("Alen, Grand Marshal", AiPersonality.STRATEGIST, Variant.DOUBLE_WAR,
                    "The campaign final: two-card sums and a ruthless commander.")
    );

    private Campaign() {}

    public static Opponent opponentAt(int stage) {
        int index = Math.max(0, Math.min(stage, LADDER.size() - 1));
        return LADDER.get(index);
    }

    public static WarRules rulesFor(Opponent opponent) {
        return WarRules.forVariant(opponent.variant());
    }

    public static boolean isComplete(int stage) {
        return stage >= LADDER.size();
    }
}
