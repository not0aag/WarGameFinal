package com.alen.war;

import com.alen.war.cli.CliOptions;
import com.alen.war.control.AiPersonality;
import com.alen.war.engine.Variant;
import com.alen.war.engine.WarGame;
import com.alen.war.engine.WarRules;
import com.alen.war.mode.Campaign;
import com.alen.war.mode.MatchFactory;
import com.alen.war.mode.SimulationReport;
import com.alen.war.mode.SimulationRunner;
import com.alen.war.mode.Tournament;
import com.alen.war.model.WarPlayer;
import com.alen.war.stats.LifetimeStats;
import com.alen.war.stats.StatsStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VariantAndModeTest {

    @Test
    void multiPlayerMatchConservesCardsAndFinishes() {
        WarRules rules = WarRules.forVariant(Variant.MULTI_PLAYER).toBuilder().maxRounds(4000).build();
        WarGame game = new WarGame("melee", rules, new Random(8));
        game.addPlayer(new WarPlayer("A"));
        game.addPlayer(new WarPlayer("B"));
        game.addPlayer(new WarPlayer("C"));
        game.play();
        assertEquals(52, game.result().cardsInPlay());
        assertTrue(game.isFinished());
    }

    @Test
    void doubleWarAndSpeedWarTerminate() {
        for (Variant variant : List.of(Variant.DOUBLE_WAR, Variant.SPEED_WAR, Variant.WAR_COMMANDER)) {
            WarRules rules = WarRules.forVariant(variant).toBuilder().maxRounds(3000).build();
            List<MatchFactory.Seat> seats = MatchFactory.twoPlayer(
                    "A", MatchFactory.SeatKind.AI, AiPersonality.STEADY,
                    "B", MatchFactory.SeatKind.AI, AiPersonality.STRATEGIST
            );
            WarGame game = MatchFactory.create(variant.name(), rules, 21L, seats);
            game.play();
            assertEquals(52, game.result().cardsInPlay(), variant.name());
        }
    }

    @Test
    void simulationIsReproducibleForASeed() {
        SimulationReport a = SimulationRunner.run(8, 42L, WarRules.classic(), List.of("Aditya", "Alen"));
        SimulationReport b = SimulationRunner.run(8, 42L, WarRules.classic(), List.of("Aditya", "Alen"));
        assertEquals(a.roundSamples, b.roundSamples);
        assertEquals(a.winsByPlayer, b.winsByPlayer);
        assertTrue(a.cardsConserved);
        assertTrue(b.cardsConserved);
    }

    @Test
    void campaignLadderHasFiveStages() {
        assertEquals(5, Campaign.LADDER.size());
        assertEquals("Alen, Grand Marshal", Campaign.opponentAt(4).name());
        assertTrue(Campaign.isComplete(5));
    }

    @Test
    void tournamentProducesAChampion() {
        List<Tournament.Entrant> entrants = Tournament.seedEntrants(4, null, new Random(1));
        Tournament tournament = new Tournament(entrants, WarRules.classic().toBuilder().maxRounds(2000).build(), 99L);
        Tournament.Entrant champion = tournament.play((left, right) -> left);
        assertNotNull(champion);
        assertEquals(3, tournament.history().size());
    }

    @Test
    void statsRoundTripThroughJson(@TempDir Path dir) {
        Path file = dir.resolve("stats.json");
        StatsStore store = new StatsStore(file);
        store.stats().recordGame(true, 120, 7, 3, 4);
        store.stats().campaignStage = 2;
        store.save();

        StatsStore reloaded = new StatsStore(file);
        LifetimeStats stats = reloaded.stats();
        assertEquals(1, stats.gamesPlayed);
        assertEquals(1, stats.gamesWon);
        assertEquals(120, stats.longestGame);
        assertEquals(3, stats.biggestWar);
        assertEquals(2, stats.campaignStage);
        assertTrue(stats.achievements.contains("FIRST_BLOOD"));
        assertTrue(stats.achievements.contains("WAR_HERO"));
    }

    @Test
    void cliParsesSimulationFlags() {
        CliOptions options = CliOptions.parse(new String[]{
                "--simulate", "50", "--seed", "7", "--variant", "speed", "--no-color", "--players", "Aditya,Alen"
        });
        assertEquals(50, options.simulate);
        assertEquals(7L, options.seed);
        assertEquals(Variant.SPEED_WAR, options.variant);
        assertTrue(options.noColor);
        assertEquals(List.of("Aditya", "Alen"), options.players);
    }
}
