package com.alen.war.control;

import com.alen.war.engine.Ability;

/**
 * Controller that never spends abilities. Used for classic variants and tests.
 */
public final class PassiveController implements PlayerController {

    private final String name;
    private final boolean human;

    public PassiveController(String name, boolean human) {
        this.name = name;
        this.human = human;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean human() {
        return human;
    }

    @Override
    public Ability chooseAbility(BattleView view) {
        return Ability.NONE;
    }
}
