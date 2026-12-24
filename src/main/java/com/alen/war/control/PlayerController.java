package com.alen.war.control;

import com.alen.war.engine.Ability;

/**
 * Chooses War Commander actions. Classic variants always receive {@link Ability#NONE}.
 */
public interface PlayerController {

    String name();

    boolean human();

    Ability chooseAbility(BattleView view);

    /**
     * After a Scout, the controller may revise its planned ability.
     */
    default Ability afterScout(BattleView view, Ability planned) {
        return planned;
    }
}
