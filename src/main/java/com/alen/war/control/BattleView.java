package com.alen.war.control;

import com.alen.war.engine.Ability;
import com.alen.war.model.Card;

import java.util.List;
import java.util.Map;

/**
 * Snapshot a controller may inspect before choosing an ability. Hidden information
 * (opponent cards) is omitted unless a Scout has already revealed it.
 */
public record BattleView(
        String selfName,
        int selfHandSize,
        Card selfTopCard,
        List<Card> selfTopWindow,
        Map<String, Integer> opponentHandSizes,
        Card scoutedOpponentCard,
        Map<Ability, Integer> remainingCharges,
        int roundNumber,
        int cardsInPlay
) {
}
