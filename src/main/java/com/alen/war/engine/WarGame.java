package com.alen.war.engine;

import com.alen.war.control.BattleView;
import com.alen.war.control.PassiveController;
import com.alen.war.control.PlayerController;
import com.alen.war.model.Card;
import com.alen.war.model.Games;
import com.alen.war.model.GroupOfCards;
import com.alen.war.model.Player;
import com.alen.war.model.WarCard;
import com.alen.war.model.WarPlayer;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * Pure War engine. Deals, resolves battles and recursive wars, conserves every card,
 * and emits {@link WarEvent}s. UI, stats, and tests all drive this class.
 */
public final class WarGame extends Games {

    private final WarRules rules;
    private final Random random;
    private final List<WarListener> listeners = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    private final Map<Player, PlayerController> controllers = new IdentityHashMap<>();
    private final Map<Player, EnumMap<Ability, Integer>> charges = new IdentityHashMap<>();
    private final Set<String> seenStates = new HashSet<>();
    private final List<Card> tablePile = new ArrayList<>();

    private GroupOfCards deck;
    private boolean dealt;
    private boolean finished;
    private int round;
    private int warsFought;
    private int deepestWar;
    private int cardsAtStart;
    private Player winner;
    private EndReason endReason;
    private GameResult result;
    private final Map<Player, Ability> deployedShields = new IdentityHashMap<>();

    public WarGame(String name, WarRules rules, Random random) {
        super(name);
        this.rules = Objects.requireNonNull(rules, "rules");
        this.random = Objects.requireNonNull(random, "random");
        this.deck = GroupOfCards.standardShuffled(random, rules.lowestRank());
    }

    public WarRules rules() {
        return rules;
    }

    public Random random() {
        return random;
    }

    public int round() {
        return round;
    }

    public boolean isFinished() {
        return finished;
    }

    public GameResult result() {
        return result;
    }

    public List<String> log() {
        return List.copyOf(log);
    }

    public void addListener(WarListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void setController(Player player, PlayerController controller) {
        controllers.put(player, controller);
    }

    public PlayerController controllerOf(Player player) {
        return controllers.computeIfAbsent(player, p -> new PassiveController(p.getName(), false));
    }

    /**
     * Deal a shuffled deck round-robin. Safe to call once.
     */
    public void setup() {
        if (dealt) {
            return;
        }
        if (players.size() < rules.variant().minimumPlayers()) {
            throw new IllegalStateException(
                    rules.variant().displayName() + " needs at least " + rules.variant().minimumPlayers() + " players");
        }
        if (players.size() > rules.variant().maximumPlayers()) {
            throw new IllegalStateException(
                    rules.variant().displayName() + " allows at most " + rules.variant().maximumPlayers() + " players");
        }
        deck.deal(players);
        dealt = true;
        cardsAtStart = totalCardsInHands();
        initCharges();
        emit(new WarEvent.GameStarted(getName(), playerNames(), cardsAtStart, rules.variant()));
        assertConservation();
    }

    /**
     * Skip dealing and trust the hands already given to the players. Used by tests
     * that need a rigged layout.
     */
    public void usePreparedHands() {
        dealt = true;
        cardsAtStart = totalCardsInHands();
        initCharges();
        emit(new WarEvent.GameStarted(getName(), playerNames(), cardsAtStart, rules.variant()));
        assertConservation();
    }

    private void initCharges() {
        for (Player player : players) {
            EnumMap<Ability, Integer> map = new EnumMap<>(Ability.class);
            int n = rules.abilitiesEnabled() ? rules.commanderCharges() : 0;
            map.put(Ability.SCOUT, n);
            map.put(Ability.SWAP, n);
            map.put(Ability.SHIELD, n);
            charges.put(player, map);
        }
    }

    public void replaceDeck(GroupOfCards deck) {
        this.deck = Objects.requireNonNull(deck, "deck");
        this.dealt = false;
    }

    @Override
    public void play() {
        if (!dealt) {
            setup();
        }
        while (!finished) {
            playRound();
        }
    }

    /**
     * Play a single battle, including any wars it triggers. Returns false when the match is over.
     */
    public boolean playRound() {
        if (!dealt) {
            setup();
        }
        if (finished) {
            return false;
        }
        List<Player> active = activePlayers();
        if (active.size() <= 1) {
            finishByElimination();
            return false;
        }
        if (round >= rules.maxRounds()) {
            finishByTiebreak(EndReason.MAX_ROUNDS_TIEBREAK);
            return false;
        }

        round++;
        emit(new WarEvent.RoundStarted(round, handSizes()));

        deployedShields.clear();
        Map<Player, Ability> chosen = chooseAbilities(active);
        applySwaps(chosen);
        applyScouts(chosen, active);
        armShields(chosen);

        tablePile.clear();
        List<Committed> committed = new ArrayList<>();
        List<WarCard> faceUp = new ArrayList<>();
        List<Player> battlers = new ArrayList<>();

        for (Player player : active) {
            List<Card> played = drawBattleCards(player);
            if (played.isEmpty()) {
                continue;
            }
            battlers.add(player);
            for (Card card : played) {
                tablePile.add(card);
                committed.add(new Committed(player, card));
                faceUp.add(WarCard.faceUp(card, player.getName()));
            }
        }

        emit(new WarEvent.CardsPlayed(round, List.copyOf(faceUp)));

        if (battlers.size() <= 1) {
            awardPile(battlers.isEmpty() ? active.get(0) : battlers.get(0), false);
            afterRound();
            return !finished;
        }

        List<Player> leaders = leadersAmong(battlers, faceUpByPlayer(faceUp));
        if (leaders.size() == 1) {
            Player victor = leaders.get(0);
            Player shielder = losingShielder(battlers, victor);
            if (shielder != null) {
                voidRound(committed, shielder.getName());
            } else {
                awardPile(victor, false);
            }
        } else {
            resolveWar(leaders, 1);
        }

        afterRound();
        return !finished;
    }

    private void resolveWar(List<Player> combatants, int depth) {
        warsFought++;
        deepestWar = Math.max(deepestWar, depth);
        List<String> names = combatants.stream().map(Player::getName).toList();
        emit(new WarEvent.WarDeclared(round, depth, names));

        List<WarCard> warCards = new ArrayList<>();
        List<Player> stillIn = new ArrayList<>();
        Map<Player, List<Card>> faceUp = new LinkedHashMap<>();

        for (Player player : combatants) {
            WarContribution contribution = contributeToWar(player);
            for (Card down : contribution.faceDown) {
                tablePile.add(down);
                warCards.add(WarCard.faceDown(down, player.getName()));
            }
            for (Card up : contribution.faceUp) {
                tablePile.add(up);
                warCards.add(WarCard.faceUp(up, player.getName()));
            }
            if (!contribution.faceUp.isEmpty()) {
                stillIn.add(player);
                faceUp.put(player, contribution.faceUp);
            } else if (contribution.forfeitedRemaining) {
                emit(new WarEvent.Info(player.getName() + " cannot cover the war and forfeits remaining cards."));
            }
        }

        emit(new WarEvent.WarCardsPlayed(round, depth, List.copyOf(warCards)));

        if (stillIn.isEmpty()) {
            Player fallback = richest(combatants);
            if (fallback == null) {
                fallback = richest(activePlayers());
            }
            if (fallback != null) {
                awardPile(fallback, true);
            }
            return;
        }
        if (stillIn.size() == 1) {
            awardPile(stillIn.get(0), true);
            return;
        }

        List<Player> leaders = leadersAmong(stillIn, faceUp);
        if (leaders.size() == 1) {
            awardPile(leaders.get(0), true);
        } else {
            resolveWar(leaders, depth + 1);
        }
    }

    private WarContribution contributeToWar(Player player) {
        WarContribution contribution = new WarContribution();
        int battleNeed = rules.battleCardsPerPlayer();
        int faceDownNeed = rules.faceDownCards();
        int available = player.getHandSize();

        if (available == 0) {
            return contribution;
        }

        InsufficientCardsPolicy policy = rules.insufficientPolicy();
        boolean canCover = available >= faceDownNeed + 1;

        if (!canCover && policy == InsufficientCardsPolicy.LOSE_IMMEDIATELY) {
            while (player.hasCards()) {
                contribution.faceDown.add(player.playCard());
            }
            contribution.forfeitedRemaining = true;
            return contribution;
        }

        int faceDown;
        if (canCover) {
            faceDown = faceDownNeed;
        } else if (policy == InsufficientCardsPolicy.ALL_IN) {
            faceDown = Math.max(0, available - 1);
        } else {
            // LAST_CARD_FACE_UP: spare the last card (or last battleNeed cards) for the flip.
            faceDown = Math.max(0, available - 1);
            faceDown = Math.min(faceDown, faceDownNeed);
        }

        for (int i = 0; i < faceDown && player.hasCards(); i++) {
            contribution.faceDown.add(player.playCard());
        }
        int upNeed = Math.min(battleNeed, player.getHandSize());
        if (upNeed == 0 && player.hasCards()) {
            upNeed = 1;
        }
        for (int i = 0; i < upNeed && player.hasCards(); i++) {
            Card card = player.play();
            if (card != null) {
                contribution.faceUp.add(card);
            }
        }
        return contribution;
    }

    private List<Card> drawBattleCards(Player player) {
        List<Card> played = new ArrayList<>();
        int need = rules.battleCardsPerPlayer();
        for (int i = 0; i < need && player.hasCards(); i++) {
            Card card = player.play();
            if (card != null) {
                played.add(card);
            }
        }
        return played;
    }

    private Map<Player, Ability> chooseAbilities(List<Player> active) {
        Map<Player, Ability> chosen = new IdentityHashMap<>();
        if (!rules.abilitiesEnabled()) {
            for (Player player : active) {
                chosen.put(player, Ability.NONE);
            }
            return chosen;
        }
        for (Player player : active) {
            BattleView view = viewFor(player, null);
            Ability ability = controllerOf(player).chooseAbility(view);
            if (ability == null) {
                ability = Ability.NONE;
            }
            if (ability != Ability.NONE && remaining(player, ability) <= 0) {
                ability = Ability.NONE;
            }
            chosen.put(player, ability);
        }
        return chosen;
    }

    private void applySwaps(Map<Player, Ability> chosen) {
        for (Map.Entry<Player, Ability> entry : chosen.entrySet()) {
            if (entry.getValue() != Ability.SWAP) {
                continue;
            }
            Player player = entry.getKey();
            spend(player, Ability.SWAP);
            int window = Math.min(5, player.getHandSize());
            int bestOffset = 0;
            int bestValue = player.peekTop() == null ? -1 : player.peekTop().rank().value();
            List<Card> snap = player.snapshotHand();
            for (int i = 1; i < window; i++) {
                if (snap.get(i).rank().value() > bestValue) {
                    bestValue = snap.get(i).rank().value();
                    bestOffset = i;
                }
            }
            if (bestOffset > 0) {
                player.swapTopWith(bestOffset);
                emit(new WarEvent.AbilityUsed(player.getName(), Ability.SWAP,
                        "moved " + snap.get(bestOffset).shortName() + " to the front"));
            } else {
                emit(new WarEvent.AbilityUsed(player.getName(), Ability.SWAP, "no stronger card in reach"));
            }
        }
    }

    private void applyScouts(Map<Player, Ability> chosen, List<Player> active) {
        for (Player player : active) {
            if (chosen.get(player) != Ability.SCOUT) {
                continue;
            }
            spend(player, Ability.SCOUT);
            Player opponent = opponentOf(player, active);
            Card peeked = opponent == null ? null : opponent.peekTop();
            String detail = peeked == null ? "no card to scout" : "saw " + peeked;
            emit(new WarEvent.AbilityUsed(player.getName(), Ability.SCOUT, detail));
            BattleView view = viewFor(player, peeked);
            Ability revised = controllerOf(player).afterScout(view, Ability.SCOUT);
            if (revised != null && revised != Ability.SCOUT && revised != Ability.NONE
                    && remaining(player, revised) > 0) {
                chosen.put(player, revised);
                if (revised == Ability.SWAP) {
                    applySingleSwap(player);
                }
            }
        }
    }

    private void applySingleSwap(Player player) {
        spend(player, Ability.SWAP);
        int window = Math.min(5, player.getHandSize());
        int bestOffset = 0;
        int bestValue = player.peekTop() == null ? -1 : player.peekTop().rank().value();
        List<Card> snap = player.snapshotHand();
        for (int i = 1; i < window; i++) {
            if (snap.get(i).rank().value() > bestValue) {
                bestValue = snap.get(i).rank().value();
                bestOffset = i;
            }
        }
        if (bestOffset > 0) {
            player.swapTopWith(bestOffset);
            emit(new WarEvent.AbilityUsed(player.getName(), Ability.SWAP,
                    "moved " + snap.get(bestOffset).shortName() + " to the front"));
        }
    }

    private BattleView viewFor(Player player, Card scouted) {
        Map<String, Integer> opponents = new LinkedHashMap<>();
        for (Player other : players) {
            if (other != player) {
                opponents.put(other.getName(), other.getHandSize());
            }
        }
        List<Card> window = player.snapshotHand();
        if (window.size() > 5) {
            window = window.subList(0, 5);
        }
        Map<Ability, Integer> remaining = new EnumMap<>(Ability.class);
        remaining.put(Ability.SCOUT, remaining(player, Ability.SCOUT));
        remaining.put(Ability.SWAP, remaining(player, Ability.SWAP));
        remaining.put(Ability.SHIELD, remaining(player, Ability.SHIELD));
        return new BattleView(
                player.getName(),
                player.getHandSize(),
                player.peekTop(),
                List.copyOf(window),
                opponents,
                scouted,
                remaining,
                round,
                rules.expectedDeckSize()
        );
    }

    private List<Player> leadersAmong(List<Player> battlers, Map<Player, List<Card>> faceUp) {
        int best = Integer.MIN_VALUE;
        Map<Player, Integer> scores = new IdentityHashMap<>();
        for (Player player : battlers) {
            int score = score(faceUp.getOrDefault(player, List.of()));
            scores.put(player, score);
            if (score > best) {
                best = score;
            }
        }
        List<Player> leaders = new ArrayList<>();
        for (Player player : battlers) {
            if (scores.get(player) == best) {
                leaders.add(player);
            }
        }
        if (leaders.size() > 1 && rules.suitsAsTiebreaker() && rules.battleCardsPerPlayer() == 1) {
            Card bestCard = null;
            Player bestPlayer = null;
            boolean unique = true;
            for (Player player : leaders) {
                Card card = faceUp.get(player).get(0);
                if (bestCard == null) {
                    bestCard = card;
                    bestPlayer = player;
                } else {
                    int cmp = card.compareBattle(bestCard, rules.acesHigh(), true);
                    if (cmp > 0) {
                        bestCard = card;
                        bestPlayer = player;
                        unique = true;
                    } else if (cmp == 0) {
                        unique = false;
                    }
                }
            }
            if (unique && bestPlayer != null) {
                return List.of(bestPlayer);
            }
        }
        return leaders;
    }

    private int score(List<Card> cards) {
        if (cards.isEmpty()) {
            return Integer.MIN_VALUE;
        }
        if (rules.variant() == Variant.DOUBLE_WAR) {
            int sum = 0;
            for (Card card : cards) {
                sum += card.battleValue(rules.acesHigh());
            }
            return sum;
        }
        int best = Integer.MIN_VALUE;
        for (Card card : cards) {
            best = Math.max(best, card.battleValue(rules.acesHigh()));
        }
        return best;
    }

    private Map<Player, List<Card>> faceUpByPlayer(List<WarCard> faceUp) {
        Map<String, Player> byName = new LinkedHashMap<>();
        for (Player player : players) {
            byName.put(player.getName(), player);
        }
        Map<Player, List<Card>> map = new IdentityHashMap<>();
        for (WarCard warCard : faceUp) {
            Player player = byName.get(warCard.ownerName());
            map.computeIfAbsent(player, p -> new ArrayList<>()).add(warCard.card());
        }
        return map;
    }

    private void armShields(Map<Player, Ability> chosen) {
        if (!rules.abilitiesEnabled()) {
            return;
        }
        for (Map.Entry<Player, Ability> entry : chosen.entrySet()) {
            if (entry.getValue() == Ability.SHIELD && remaining(entry.getKey(), Ability.SHIELD) > 0) {
                spend(entry.getKey(), Ability.SHIELD);
                deployedShields.put(entry.getKey(), Ability.SHIELD);
                emit(new WarEvent.AbilityUsed(entry.getKey().getName(), Ability.SHIELD, "shield raised"));
            }
        }
    }

    private Player losingShielder(List<Player> battlers, Player victor) {
        for (Player player : battlers) {
            if (player != victor && deployedShields.containsKey(player)) {
                return player;
            }
        }
        return null;
    }

    private void voidRound(List<Committed> committed, String shieldedBy) {
        for (Committed item : committed) {
            item.owner.addCard(item.card);
        }
        tablePile.clear();
        emit(new WarEvent.RoundVoided(round, shieldedBy));
        emit(new WarEvent.AbilityUsed(shieldedBy, Ability.SHIELD, "the battle is voided"));
    }

    private void awardPile(Player victor, boolean afterWar) {
        List<Card> pile = new ArrayList<>(tablePile);
        tablePile.clear();
        victor.collectCards(pile, rules.collectOrder(), random);
        emit(new WarEvent.RoundWon(round, victor.getName(), pile.size(), afterWar));
    }

    private void afterRound() {
        assertConservation();
        for (Player player : List.copyOf(players)) {
            if (!player.hasCards()) {
                emit(new WarEvent.PlayerEliminated(player.getName()));
            }
        }
        List<Player> active = activePlayers();
        if (active.size() <= 1) {
            finishByElimination();
            return;
        }
        if (round >= rules.maxRounds()) {
            finishByTiebreak(EndReason.MAX_ROUNDS_TIEBREAK);
            return;
        }
        if (rules.detectLoops()) {
            String fingerprint = fingerprint();
            if (!seenStates.add(fingerprint)) {
                finishByTiebreak(EndReason.LOOP_TIEBREAK);
            }
        }
    }

    private void finishByElimination() {
        collectTableIntoRichest();
        List<Player> active = activePlayers();
        if (active.size() == 1) {
            winner = active.get(0);
            endReason = EndReason.LAST_PLAYER_STANDING;
        } else {
            finishByTiebreak(EndReason.DRAW);
            return;
        }
        complete();
    }

    private void finishByTiebreak(EndReason reason) {
        collectTableIntoRichest();
        Player richest = richest(players);
        boolean unique = richest != null;
        if (richest != null) {
            for (Player player : players) {
                if (player != richest && player.getHandSize() == richest.getHandSize()) {
                    unique = false;
                    break;
                }
            }
        }
        if (unique) {
            winner = richest;
            endReason = reason;
        } else {
            winner = null;
            endReason = EndReason.DRAW;
        }
        complete();
    }

    private void collectTableIntoRichest() {
        if (tablePile.isEmpty()) {
            return;
        }
        Player richest = richest(players);
        if (richest != null) {
            richest.collectCards(new ArrayList<>(tablePile), rules.collectOrder(), random);
        }
        tablePile.clear();
    }

    private void complete() {
        finished = true;
        assertConservation();
        result = new GameResult(
                winner,
                endReason,
                round,
                warsFought,
                deepestWar,
                totalCardsInHands(),
                handSizes(),
                List.copyOf(log)
        );
        emit(new WarEvent.GameOver(result));
    }

    @Override
    public Player determineWinner() {
        if (!finished) {
            List<Player> active = activePlayers();
            if (active.size() == 1) {
                return active.get(0);
            }
            return richest(players);
        }
        return winner;
    }

    public WarPlayer getPlayer1() {
        return (WarPlayer) players.get(0);
    }

    public WarPlayer getPlayer2() {
        return (WarPlayer) players.get(1);
    }

    public int cardsInPlay() {
        return totalCardsInHands() + tablePile.size();
    }

    public Map<String, Integer> handSizes() {
        Map<String, Integer> sizes = new LinkedHashMap<>();
        for (Player player : players) {
            sizes.put(player.getName(), player.getHandSize());
        }
        return sizes;
    }

    private List<Player> activePlayers() {
        List<Player> active = new ArrayList<>();
        for (Player player : players) {
            if (player.hasCards()) {
                active.add(player);
            }
        }
        return active;
    }

    private Player richest(List<Player> pool) {
        Player best = null;
        for (Player player : pool) {
            if (best == null || player.getHandSize() > best.getHandSize()) {
                best = player;
            }
        }
        return best;
    }

    private Player opponentOf(Player player, List<Player> active) {
        for (Player other : active) {
            if (other != player) {
                return other;
            }
        }
        return null;
    }

    private int remaining(Player player, Ability ability) {
        EnumMap<Ability, Integer> map = charges.get(player);
        if (map == null) {
            return 0;
        }
        return map.getOrDefault(ability, 0);
    }

    private void spend(Player player, Ability ability) {
        EnumMap<Ability, Integer> map = charges.get(player);
        if (map == null) {
            return;
        }
        map.put(ability, Math.max(0, map.getOrDefault(ability, 0) - 1));
    }

    private String fingerprint() {
        StringBuilder sb = new StringBuilder();
        for (Player player : players) {
            sb.append(player.getName()).append('=');
            for (Card card : player.snapshotHand()) {
                sb.append(card.suit().name().charAt(0)).append(card.rank().value()).append(',');
            }
            sb.append(';');
        }
        return sb.toString();
    }

    private List<String> playerNames() {
        return players.stream().map(Player::getName).toList();
    }

    private void emit(WarEvent event) {
        log.add(event.toString());
        for (WarListener listener : listeners) {
            listener.onEvent(event);
        }
    }

    private void assertConservation() {
        int actual = cardsInPlay();
        if (actual != cardsAtStart) {
            throw new IllegalStateException(
                    "Card conservation broken: expected " + cardsAtStart + " cards in play, found " + actual);
        }
    }

    private static final class Committed {
        final Player owner;
        final Card card;

        Committed(Player owner, Card card) {
            this.owner = owner;
            this.card = card;
        }
    }

    private static final class WarContribution {
        final List<Card> faceDown = new ArrayList<>();
        final List<Card> faceUp = new ArrayList<>();
        boolean forfeitedRemaining;
    }
}
