package com.alen.war.ui;

import com.alen.war.Admin;
import com.alen.war.cli.CliOptions;
import com.alen.war.control.AiPersonality;
import com.alen.war.engine.Ability;
import com.alen.war.engine.GameResult;
import com.alen.war.engine.Variant;
import com.alen.war.engine.WarEvent;
import com.alen.war.engine.WarGame;
import com.alen.war.engine.WarRules;
import com.alen.war.mode.Campaign;
import com.alen.war.mode.MatchFactory;
import com.alen.war.mode.ReplayStore;
import com.alen.war.mode.SimulationReport;
import com.alen.war.mode.SimulationRunner;
import com.alen.war.mode.Tournament;
import com.alen.war.model.Player;
import com.alen.war.model.WarCard;
import com.alen.war.stats.Achievement;
import com.alen.war.stats.LifetimeStats;
import com.alen.war.stats.StatsStore;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

/**
 * Primary ANSI / plain-text interface: menus, paced matches, campaign, tournament,
 * simulation lab, replay, and lifetime stats.
 */
public final class TerminalApp {

    private final Ansi ansi;
    private final Scanner scanner;
    private final StatsStore store;
    private final boolean unicode;
    private boolean autoPlay;
    private int autoDelayMs = 0;
    private int warsWonByHuman;
    private String humanName = "You";

    public TerminalApp(Ansi ansi, StatsStore store) {
        this.ansi = ansi;
        this.store = store;
        this.scanner = new Scanner(System.in);
        this.unicode = ansi.enabled();
    }

    public void run(CliOptions options) {
        if (options.help) {
            System.out.print(CliOptions.helpText());
            return;
        }
        if (options.error != null) {
            System.out.println(options.error);
            System.out.print(CliOptions.helpText());
            return;
        }
        if (options.stats) {
            printStats();
            return;
        }
        if (options.simulate != null) {
            long seed = options.seed == null ? 42L : options.seed;
            WarRules rules = rulesFrom(options);
            List<String> names = options.players.isEmpty() ? List.of("Aditya", "Alen") : options.players;
            if (options.variant == Variant.MULTI_PLAYER && names.size() < 3) {
                names = List.of("Aditya", "Alen", "Riley");
            }
            SimulationReport report = SimulationRunner.run(options.simulate, seed, rules, names);
            printSimulation(report);
            if (options.simulate >= 100) {
                store.stats().unlock(Achievement.SIMULATIONIST);
                store.save();
            }
            return;
        }
        if (options.demo) {
            runDemo(options);
            return;
        }
        if (!options.players.isEmpty() || options.seed != null || options.variant != Variant.CLASSIC) {
            runCliMatch(options);
            return;
        }
        banner();
        menuLoop();
    }

    private void menuLoop() {
        while (true) {
            System.out.println();
            System.out.println(ansi.bold("Main Menu"));
            System.out.println("  1) Quick Match");
            System.out.println("  2) Spectator (AI vs AI)");
            System.out.println("  3) Campaign");
            System.out.println("  4) Tournament");
            System.out.println("  5) Simulation Lab");
            System.out.println("  6) Replay last match");
            System.out.println("  7) Lifetime stats");
            System.out.println("  8) Rules");
            System.out.println("  9) Swing table");
            System.out.println("  0) Quit");
            System.out.print(ansi.cyan("> "));
            String choice = readLine();
            switch (choice) {
                case "1" -> quickMatch();
                case "2" -> spectator();
                case "3" -> campaign();
                case "4" -> tournament();
                case "5" -> simulationLab();
                case "6" -> replayLast();
                case "7" -> printStats();
                case "8" -> printRules();
                case "9" -> SwingWarGui.launch(store);
                case "0", "q", "Q" -> {
                    System.out.println(ansi.yellow("Until the next war."));
                    return;
                }
                default -> System.out.println("Choose a number from the menu.");
            }
        }
    }

    private void quickMatch() {
        humanName = ask("Your name", "You");
        Variant variant = askVariant();
        AiPersonality personality = askPersonality();
        List<MatchFactory.Seat> seats = new ArrayList<>();
        seats.add(new MatchFactory.Seat(humanName, MatchFactory.SeatKind.HUMAN, null));
        if (variant == Variant.MULTI_PLAYER) {
            int extra = askInt("Opponents (2-5)", 2, 2, 5);
            String[] names = {"Riley", "Sam", "Gina", "Sage", "Nova"};
            AiPersonality[] styles = AiPersonality.values();
            for (int i = 0; i < extra; i++) {
                seats.add(new MatchFactory.Seat(names[i], MatchFactory.SeatKind.AI, styles[i % styles.length]));
            }
        } else {
            seats.add(new MatchFactory.Seat(personality.displayName() + " AI", MatchFactory.SeatKind.AI, personality));
        }
        long seed = askSeed();
        playInteractive(variant, seats, seed, true);
    }

    private void spectator() {
        Variant variant = askVariant();
        AiPersonality left = askPersonality();
        AiPersonality right = askPersonality();
        List<MatchFactory.Seat> seats = new ArrayList<>();
        seats.add(new MatchFactory.Seat(left.displayName() + "-A", MatchFactory.SeatKind.AI, left));
        seats.add(new MatchFactory.Seat(right.displayName() + "-B", MatchFactory.SeatKind.AI, right));
        if (variant == Variant.MULTI_PLAYER) {
            seats.add(new MatchFactory.Seat("Riley", MatchFactory.SeatKind.AI, AiPersonality.STEADY));
        }
        autoPlay = true;
        autoDelayMs = 40;
        playInteractive(variant, seats, askSeed(), false);
        autoPlay = false;
    }

    private void campaign() {
        LifetimeStats stats = store.stats();
        if (Campaign.isComplete(stats.campaignStage)) {
            System.out.println(ansi.yellow("Campaign already cleared. Resetting the ladder."));
            stats.campaignStage = 0;
        }
        Campaign.Opponent opponent = Campaign.opponentAt(stats.campaignStage);
        System.out.println(ansi.bold("Campaign — stage " + (stats.campaignStage + 1) + "/" + Campaign.LADDER.size()));
        System.out.println(opponent.name() + ": " + opponent.blurb());
        humanName = ask("Your name", humanName);
        List<MatchFactory.Seat> seats = List.of(
                new MatchFactory.Seat(humanName, MatchFactory.SeatKind.HUMAN, null),
                new MatchFactory.Seat(opponent.name(), MatchFactory.SeatKind.AI, opponent.personality())
        );
        GameResult result = playInteractive(opponent.variant(), seats, System.currentTimeMillis(), true);
        if (result != null && result.winner() != null && result.winner().getName().equals(humanName)) {
            stats.campaignWins++;
            stats.campaignStage++;
            if (Campaign.isComplete(stats.campaignStage)) {
                stats.unlock(Achievement.CAMPAIGN_CHAMPION);
                System.out.println(ansi.yellow("Campaign champion! The Grand Tournament banner is yours."));
            } else {
                System.out.println(ansi.green("Victory. Next opponent unlocked."));
            }
        } else {
            System.out.println(ansi.red("Defeat. The ladder holds. Challenge this opponent again from the menu."));
        }
        store.save();
    }

    private void tournament() {
        int size = askInt("Bracket size (4/8/16)", 4, 4, 16);
        if (size != 4 && size != 8 && size != 16) {
            size = 4;
        }
        humanName = ask("Your name (blank for all-AI)", humanName);
        boolean human = humanName != null && !humanName.isBlank() && !humanName.equals("-");
        long seed = askSeed();
        List<Tournament.Entrant> entrants = Tournament.seedEntrants(size, human ? humanName : null, new Random(seed));
        System.out.println(ansi.bold("Entrants:"));
        for (Tournament.Entrant entrant : entrants) {
            System.out.println("  - " + entrant.name() + (entrant.human() ? " (you)" : " [" + entrant.personality().displayName() + "]"));
        }
        Tournament bracket = new Tournament(entrants, WarRules.classic(), seed);
        Tournament.Entrant champion = bracket.play((left, right) -> {
            System.out.println(ansi.magenta("Your tournament match: " + left.name() + " vs " + right.name()));
            String humanSeat = left.human() ? left.name() : right.name();
            String aiSeat = left.human() ? right.name() : left.name();
            AiPersonality personality = left.human() ? right.personality() : left.personality();
            List<MatchFactory.Seat> seats = List.of(
                    new MatchFactory.Seat(humanSeat, MatchFactory.SeatKind.HUMAN, null),
                    new MatchFactory.Seat(aiSeat, MatchFactory.SeatKind.AI, personality)
            );
            GameResult result = playInteractive(Variant.CLASSIC, seats, seed + left.name().hashCode(), true);
            String winnerName = result != null && result.winner() != null ? result.winner().getName() : left.name();
            return winnerName.equals(right.name()) ? right : left;
        });
        System.out.println();
        System.out.println(ansi.bold("Bracket results"));
        for (Tournament.MatchResult match : bracket.history()) {
            System.out.println("  " + match.left().name() + " vs " + match.right().name()
                    + " → " + match.winner().name());
        }
        System.out.println(ansi.yellow("Champion: " + champion.name()));
        if (champion.human()) {
            store.stats().tournamentsWon++;
            store.stats().unlock(Achievement.TOURNAMENT_VICTOR);
            store.save();
        }
    }

    private void simulationLab() {
        int games = askInt("How many games?", 100, 1, 5000);
        long seed = askSeed();
        Variant variant = askVariant();
        WarRules rules = WarRules.forVariant(variant);
        List<String> names = variant == Variant.MULTI_PLAYER
                ? List.of("Aditya", "Alen", "Riley")
                : List.of("Aditya", "Alen");
        System.out.println(ansi.dim("Running " + games + " games..."));
        SimulationReport report = SimulationRunner.run(games, seed, rules, names);
        printSimulation(report);
        if (games >= 100) {
            store.stats().unlock(Achievement.SIMULATIONIST);
            store.save();
        }
    }

    private void replayLast() {
        Path latest = ReplayStore.latest();
        if (latest == null) {
            System.out.println("No replay saved yet. Finish a match first.");
            return;
        }
        System.out.println(ansi.bold("Replay: " + latest.getFileName()));
        for (String line : ReplayStore.load(latest)) {
            System.out.println(ansi.dim(line));
        }
    }

    private GameResult playInteractive(Variant variant, List<MatchFactory.Seat> seats, long seed, boolean paced) {
        WarRules rules = WarRules.forVariant(variant);
        WarGame game = MatchFactory.create("War", rules, seed, seats);
        for (Player player : game.getPlayers()) {
            MatchFactory.Seat seat = seats.stream().filter(s -> s.name().equals(player.getName())).findFirst().orElse(null);
            if (seat != null && seat.kind() == MatchFactory.SeatKind.HUMAN) {
                game.setController(player, new HumanController(player.getName(), scanner, System.out::println,
                        rules.abilitiesEnabled()));
            }
        }
        warsWonByHuman = 0;
        game.addListener(event -> render(game, event, paced));
        game.setup();
        while (!game.isFinished()) {
            if (paced && !autoPlay) {
                System.out.print(ansi.dim("[Enter] next  [a]uto  [q]uit  > "));
                String line = readLine();
                if (line.equalsIgnoreCase("q")) {
                    System.out.println("Match abandoned.");
                    return game.result();
                }
                if (line.equalsIgnoreCase("a")) {
                    autoPlay = true;
                }
            } else if (autoDelayMs > 0) {
                sleep(autoDelayMs);
            }
            game.playRound();
        }
        autoPlay = false;
        GameResult result = game.result();
        afterMatch(game, result, variant);
        return result;
    }

    private void render(WarGame game, WarEvent event, boolean paced) {
        if (event instanceof WarEvent.GameStarted started) {
            System.out.println();
            System.out.println(ansi.bold(started.gameName() + " — " + started.variant().displayName()));
            System.out.println(ansi.dim(started.variant().description()));
            System.out.println("Deck: " + started.deckSize() + " cards");
        } else if (event instanceof WarEvent.RoundStarted started) {
            System.out.println();
            System.out.println(ansi.cyan("Round " + started.roundNumber()));
            int total = started.handSizes().values().stream().mapToInt(Integer::intValue).sum();
            started.handSizes().forEach((name, count) ->
                    System.out.println("  " + pad(name) + " " + CardArt.progressBar(count, Math.max(total, 1), 20, ansi)));
        } else if (event instanceof WarEvent.CardsPlayed played) {
            System.out.print(CardArt.renderRow(played.faceUpCards(), ansi, unicode));
        } else if (event instanceof WarEvent.WarDeclared war) {
            System.out.println(ansi.red(ansi.bold("  ⚔  WAR!  ⚔   depth " + war.depth()
                    + "  (" + String.join(", ", war.combatants()) + ")")));
        } else if (event instanceof WarEvent.WarCardsPlayed war) {
            System.out.print(CardArt.renderRow(war.cards(), ansi, unicode));
        } else if (event instanceof WarEvent.RoundWon won) {
            System.out.println(ansi.green(won.winnerName() + " takes " + won.pileSize() + " cards"
                    + (won.afterWar() ? " after war." : ".")));
            if (won.afterWar() && won.winnerName().equals(humanName)) {
                warsWonByHuman++;
            }
        } else if (event instanceof WarEvent.RoundVoided voided) {
            System.out.println(ansi.yellow("Shield! " + voided.shieldedBy() + " voids the battle."));
        } else if (event instanceof WarEvent.AbilityUsed used) {
            System.out.println(ansi.magenta(used.playerName() + " uses " + used.ability().displayName()
                    + " — " + used.detail()));
        } else if (event instanceof WarEvent.PlayerEliminated eliminated) {
            System.out.println(ansi.red(eliminated.playerName() + " is out of cards."));
        } else if (event instanceof WarEvent.GameOver over) {
            System.out.println();
            GameResult result = over.result();
            if (result.winner() != null) {
                System.out.println(ansi.yellow(ansi.bold("Winner: " + result.winner().getName())));
            } else {
                System.out.println(ansi.yellow("The match is a draw."));
            }
            System.out.println("Rounds: " + result.roundsPlayed()
                    + "   Wars: " + result.warsFought()
                    + "   Deepest war: " + result.deepestWar()
                    + "   Reason: " + result.reason());
            Admin.printGameStatus(game);
        } else if (event instanceof WarEvent.Info info) {
            System.out.println(ansi.dim(info.message()));
        }
    }

    private void afterMatch(WarGame game, GameResult result, Variant variant) {
        if (result == null) {
            return;
        }
        boolean humanPresent = game.getPlayers().stream().anyMatch(p -> p.getName().equals(humanName));
        boolean won = humanPresent && result.winner() != null && result.winner().getName().equals(humanName);
        store.stats().recordGame(won, result.roundsPlayed(), result.warsFought(), result.deepestWar(), warsWonByHuman);
        if (variant == Variant.WAR_COMMANDER && won) {
            store.stats().unlock(Achievement.COMMANDER);
        }
        if (variant == Variant.MULTI_PLAYER && won) {
            store.stats().unlock(Achievement.MELEE);
        }
        store.save();
        Path replay = ReplayStore.save("war-match", game.log());
        System.out.println(ansi.dim("Replay saved to " + replay));
    }

    private void runDemo(CliOptions options) {
        autoPlay = true;
        long seed = options.seed == null ? 7L : options.seed;
        List<MatchFactory.Seat> seats = List.of(
                new MatchFactory.Seat("Aditya", MatchFactory.SeatKind.AI, AiPersonality.STEADY),
                new MatchFactory.Seat("Alen", MatchFactory.SeatKind.AI, AiPersonality.STRATEGIST)
        );
        playInteractive(options.variant, seats, seed, false);
    }

    private void runCliMatch(CliOptions options) {
        List<String> names = new ArrayList<>(options.players);
        if (names.isEmpty()) {
            names.add("Aditya");
            names.add("Alen");
        }
        if (options.variant == Variant.MULTI_PLAYER && names.size() < 3) {
            names.add("Riley");
        }
        List<MatchFactory.Seat> seats = new ArrayList<>();
        seats.add(new MatchFactory.Seat(names.get(0), MatchFactory.SeatKind.HUMAN, null));
        for (int i = 1; i < names.size(); i++) {
            seats.add(new MatchFactory.Seat(names.get(i), MatchFactory.SeatKind.AI, options.personality));
        }
        long seed = options.seed == null ? System.currentTimeMillis() : options.seed;
        WarRules.Builder builder = WarRules.forVariant(options.variant).toBuilder();
        if (options.maxRounds != null) {
            builder.maxRounds(options.maxRounds);
        }
        playInteractive(options.variant, seats, seed, true);
    }

    private WarRules rulesFrom(CliOptions options) {
        WarRules.Builder builder = WarRules.forVariant(options.variant).toBuilder();
        if (options.maxRounds != null) {
            builder.maxRounds(options.maxRounds);
        }
        return builder.build();
    }

    private void printSimulation(SimulationReport report) {
        System.out.println(ansi.bold("Simulation report"));
        System.out.println("Games: " + report.games + "   Seed: " + report.seed);
        System.out.printf("Rounds  avg %.1f   median %d   min %d   max %d%n",
                report.averageRounds, report.medianRounds, report.minRounds, report.maxRounds);
        System.out.println("Draws: " + report.draws);
        System.out.println("Card conservation: " + (report.cardsConserved ? "held in every game" : "FAILED"));
        System.out.println("Wins by player:");
        report.winsByPlayer.forEach((name, wins) -> System.out.println("  " + name + ": " + wins));
        System.out.println("Wins by starting seat:");
        report.winsBySeat.forEach((name, wins) -> System.out.println("  " + name + ": " + wins));
        System.out.println("Round-length histogram:");
        System.out.print(report.asciiHistogram(8));
    }

    private void printStats() {
        LifetimeStats stats = store.stats();
        System.out.println(ansi.bold("Lifetime stats"));
        System.out.println("  Games played: " + stats.gamesPlayed);
        System.out.println("  Games won:    " + stats.gamesWon);
        System.out.println("  Games lost:   " + stats.gamesLost);
        System.out.println("  Wars fought:  " + stats.warsFought);
        System.out.println("  Wars won:     " + stats.warsWon);
        System.out.println("  Longest game: " + stats.longestGame + " rounds");
        System.out.println("  Biggest war:  depth " + stats.biggestWar);
        System.out.println("  Campaign:     stage " + stats.campaignStage + "/" + Campaign.LADDER.size());
        System.out.println("  Tournaments:  " + stats.tournamentsWon);
        System.out.println("  Achievements:");
        if (stats.achievements.isEmpty()) {
            System.out.println("    (none yet)");
        } else {
            for (String id : stats.achievements) {
                try {
                    Achievement achievement = Achievement.valueOf(id);
                    System.out.println("    ★ " + achievement.title() + " — " + achievement.description());
                } catch (IllegalArgumentException ignored) {
                    System.out.println("    ★ " + id);
                }
            }
        }
        System.out.println(ansi.dim("Saved at " + store.file()));
    }

    private void printRules() {
        System.out.println("""
                Rules
                -----
                Classic War: each player flips the top card. Higher rank wins both cards.
                A tie starts a war: three cards face down, then one face up. If those tie,
                the war repeats and the pile carries forward. Aces are high by default.

                Low cards: if you cannot cover a full war, you still play your last card
                face up. Nothing is discarded.

                The match ends when one player holds every card, or at the round limit /
                loop detector, when the larger hand wins.

                War Commander: before a battle you may spend Scout, Swap, or Shield.
                Double War: two cards each; higher sum wins.
                Speed War: wars use one face-down card.
                Melee War: three or more players; tied leaders fight a multi-way war.
                """);
        for (Ability ability : Ability.values()) {
            if (ability != Ability.NONE) {
                System.out.println("  " + ability.displayName() + ": " + ability.description());
            }
        }
    }

    private void banner() {
        System.out.println(ansi.yellow("""
                
                 ██╗    ██╗ █████╗ ██████╗ 
                 ██║    ██║██╔══██╗██╔══██╗
                 ██║ █╗ ██║███████║██████╔╝
                 ██║███╗██║██╔══██║██╔══██╗
                 ╚███╔███╔╝██║  ██║██║  ██║
                  ╚══╝╚══╝ ╚═╝  ╚═╝╚═╝  ╚═╝
                 GRAND TOURNAMENT
                """));
        System.out.println(ansi.dim("A polished War engine with campaign, brackets, and a statistics lab."));
    }

    private Variant askVariant() {
        System.out.println("Variant: 1 Classic  2 Commander  3 Melee  4 Double  5 Speed");
        return switch (readLine()) {
            case "2" -> Variant.WAR_COMMANDER;
            case "3" -> Variant.MULTI_PLAYER;
            case "4" -> Variant.DOUBLE_WAR;
            case "5" -> Variant.SPEED_WAR;
            default -> Variant.CLASSIC;
        };
    }

    private AiPersonality askPersonality() {
        System.out.println("AI: 1 Steady  2 Gambler  3 Strategist");
        return switch (readLine()) {
            case "2" -> AiPersonality.GAMBLER;
            case "3" -> AiPersonality.STRATEGIST;
            default -> AiPersonality.STEADY;
        };
    }

    private long askSeed() {
        System.out.print("Seed (blank = random): ");
        String line = readLine();
        if (line.isBlank()) {
            return System.currentTimeMillis();
        }
        try {
            return Long.parseLong(line.trim());
        } catch (NumberFormatException e) {
            return line.hashCode();
        }
    }

    private String ask(String prompt, String fallback) {
        System.out.print(prompt + " [" + fallback + "]: ");
        String line = readLine();
        return line.isBlank() ? fallback : line.trim();
    }

    private int askInt(String prompt, int fallback, int min, int max) {
        System.out.print(prompt + " [" + fallback + "]: ");
        String line = readLine();
        if (line.isBlank()) {
            return fallback;
        }
        try {
            int value = Integer.parseInt(line.trim());
            return Math.max(min, Math.min(max, value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private String readLine() {
        if (!scanner.hasNextLine()) {
            return "";
        }
        return scanner.nextLine().trim();
    }

    private static String pad(String name) {
        return String.format("%-16s", name.length() > 16 ? name.substring(0, 16) : name);
    }

    private static void sleep(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
