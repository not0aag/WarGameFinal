package com.alen.war.engine;

import com.alen.war.model.Rank;

import java.util.Objects;

/**
 * Immutable configuration for a single War match.
 */
public record WarRules(
        Variant variant,
        int faceDownCards,
        boolean acesHigh,
        boolean suitsAsTiebreaker,
        InsufficientCardsPolicy insufficientPolicy,
        CollectOrder collectOrder,
        int maxRounds,
        boolean detectLoops,
        Rank lowestRank,
        int commanderCharges
) {
    public WarRules {
        Objects.requireNonNull(variant, "variant");
        Objects.requireNonNull(insufficientPolicy, "insufficientPolicy");
        Objects.requireNonNull(collectOrder, "collectOrder");
        Objects.requireNonNull(lowestRank, "lowestRank");
        if (faceDownCards < 0) {
            throw new IllegalArgumentException("faceDownCards must be >= 0");
        }
        if (maxRounds < 1) {
            throw new IllegalArgumentException("maxRounds must be >= 1");
        }
        if (commanderCharges < 0) {
            throw new IllegalArgumentException("commanderCharges must be >= 0");
        }
    }

    public static WarRules classic() {
        return new Builder().build();
    }

    public static WarRules forVariant(Variant variant) {
        return new Builder().variant(variant).faceDownCards(variant.defaultFaceDownCards()).build();
    }

    public int expectedDeckSize() {
        int ranks = Rank.ACE.value() - lowestRank.value() + 1;
        return ranks * 4;
    }

    public int battleCardsPerPlayer() {
        return variant.battleCardsPerPlayer();
    }

    public boolean abilitiesEnabled() {
        return variant.usesAbilities();
    }

    public Builder toBuilder() {
        return new Builder()
                .variant(variant)
                .faceDownCards(faceDownCards)
                .acesHigh(acesHigh)
                .suitsAsTiebreaker(suitsAsTiebreaker)
                .insufficientPolicy(insufficientPolicy)
                .collectOrder(collectOrder)
                .maxRounds(maxRounds)
                .detectLoops(detectLoops)
                .lowestRank(lowestRank)
                .commanderCharges(commanderCharges);
    }

    public static final class Builder {
        private Variant variant = Variant.CLASSIC;
        private int faceDownCards = 3;
        private boolean acesHigh = true;
        private boolean suitsAsTiebreaker = false;
        private InsufficientCardsPolicy insufficientPolicy = InsufficientCardsPolicy.LAST_CARD_FACE_UP;
        private CollectOrder collectOrder = CollectOrder.SHUFFLED;
        private int maxRounds = 10_000;
        private boolean detectLoops = true;
        private Rank lowestRank = Rank.TWO;
        private int commanderCharges = 2;

        public Builder variant(Variant variant) {
            this.variant = variant;
            return this;
        }

        public Builder faceDownCards(int faceDownCards) {
            this.faceDownCards = faceDownCards;
            return this;
        }

        public Builder acesHigh(boolean acesHigh) {
            this.acesHigh = acesHigh;
            return this;
        }

        public Builder suitsAsTiebreaker(boolean suitsAsTiebreaker) {
            this.suitsAsTiebreaker = suitsAsTiebreaker;
            return this;
        }

        public Builder insufficientPolicy(InsufficientCardsPolicy insufficientPolicy) {
            this.insufficientPolicy = insufficientPolicy;
            return this;
        }

        public Builder collectOrder(CollectOrder collectOrder) {
            this.collectOrder = collectOrder;
            return this;
        }

        public Builder maxRounds(int maxRounds) {
            this.maxRounds = maxRounds;
            return this;
        }

        public Builder detectLoops(boolean detectLoops) {
            this.detectLoops = detectLoops;
            return this;
        }

        public Builder lowestRank(Rank lowestRank) {
            this.lowestRank = lowestRank;
            return this;
        }

        public Builder commanderCharges(int commanderCharges) {
            this.commanderCharges = commanderCharges;
            return this;
        }

        public WarRules build() {
            return new WarRules(
                    variant,
                    faceDownCards,
                    acesHigh,
                    suitsAsTiebreaker,
                    insufficientPolicy,
                    collectOrder,
                    maxRounds,
                    detectLoops,
                    lowestRank,
                    commanderCharges
            );
        }
    }
}
