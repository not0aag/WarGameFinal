package com.alen.war.control;

import com.alen.war.engine.Ability;
import com.alen.war.model.Card;
import com.alen.war.model.Rank;

import java.util.Map;
import java.util.Objects;
import java.util.Random;

/**
 * Personality-driven War Commander AI.
 */
public final class AiController implements PlayerController {

    private final String name;
    private final AiPersonality personality;
    private final Random random;

    public AiController(String name, AiPersonality personality, Random random) {
        this.name = Objects.requireNonNull(name, "name");
        this.personality = Objects.requireNonNull(personality, "personality");
        this.random = Objects.requireNonNull(random, "random");
    }

    public AiPersonality personality() {
        return personality;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean human() {
        return false;
    }

    @Override
    public Ability chooseAbility(BattleView view) {
        return switch (personality) {
            case STEADY -> steady(view);
            case GAMBLER -> gambler(view);
            case STRATEGIST -> strategist(view);
        };
    }

    @Override
    public Ability afterScout(BattleView view, Ability planned) {
        Card mine = view.selfTopCard();
        Card theirs = view.scoutedOpponentCard();
        if (mine == null || theirs == null) {
            return planned;
        }
        int cmp = Integer.compare(mine.rank().value(), theirs.rank().value());
        if (cmp < 0 && charges(view, Ability.SHIELD) > 0 && theirs.rank().value() >= Rank.JACK.value()) {
            return Ability.SHIELD;
        }
        if (cmp < 0 && charges(view, Ability.SWAP) > 0 && canImprove(view)) {
            return Ability.SWAP;
        }
        if (cmp >= 0) {
            return Ability.NONE;
        }
        return planned == Ability.SCOUT ? Ability.NONE : planned;
    }

    private Ability steady(BattleView view) {
        if (charges(view, Ability.SCOUT) > 0 && view.roundNumber() % 17 == 0) {
            return Ability.SCOUT;
        }
        return Ability.NONE;
    }

    private Ability gambler(BattleView view) {
        Card top = view.selfTopCard();
        boolean behind = behindOnCards(view);
        if (top != null && top.rank().value() <= 6 && charges(view, Ability.SHIELD) > 0 && random.nextBoolean()) {
            return Ability.SHIELD;
        }
        if (behind && charges(view, Ability.SWAP) > 0) {
            return Ability.SWAP;
        }
        if (charges(view, Ability.SCOUT) > 0 && random.nextInt(4) == 0) {
            return Ability.SCOUT;
        }
        if (charges(view, Ability.SHIELD) > 0 && random.nextInt(8) == 0) {
            return Ability.SHIELD;
        }
        return Ability.NONE;
    }

    private Ability strategist(BattleView view) {
        Card top = view.selfTopCard();
        if (charges(view, Ability.SCOUT) > 0 && (top == null || top.rank().value() <= 10)) {
            return Ability.SCOUT;
        }
        if (top != null && top.rank().value() <= 7 && canImprove(view) && charges(view, Ability.SWAP) > 0) {
            return Ability.SWAP;
        }
        if (top != null && top.rank().value() <= 5 && charges(view, Ability.SHIELD) > 0 && behindOnCards(view)) {
            return Ability.SHIELD;
        }
        return Ability.NONE;
    }

    private boolean canImprove(BattleView view) {
        Card top = view.selfTopCard();
        if (top == null) {
            return false;
        }
        for (Card card : view.selfTopWindow()) {
            if (card.rank().value() > top.rank().value()) {
                return true;
            }
        }
        return false;
    }

    private boolean behindOnCards(BattleView view) {
        int self = view.selfHandSize();
        for (int size : view.opponentHandSizes().values()) {
            if (size > self) {
                return true;
            }
        }
        return false;
    }

    private static int charges(BattleView view, Ability ability) {
        Map<Ability, Integer> remaining = view.remainingCharges();
        return remaining.getOrDefault(ability, 0);
    }
}
