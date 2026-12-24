package com.alen.war.cli;

import com.alen.war.control.AiPersonality;
import com.alen.war.engine.Variant;

import java.util.ArrayList;
import java.util.List;

/**
 * Command-line flags for headless and GUI launches.
 */
public final class CliOptions {

    public boolean help;
    public boolean noColor;
    public boolean gui;
    public boolean stats;
    public boolean demo;
    public Integer simulate;
    public Long seed;
    public Integer maxRounds;
    public Variant variant = Variant.CLASSIC;
    public AiPersonality personality = AiPersonality.STEADY;
    public final List<String> players = new ArrayList<>();
    public String error;

    public static CliOptions parse(String[] args) {
        CliOptions options = new CliOptions();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            try {
                switch (arg) {
                    case "-h", "--help" -> options.help = true;
                    case "--no-color" -> options.noColor = true;
                    case "--gui" -> options.gui = true;
                    case "--stats" -> options.stats = true;
                    case "--demo" -> options.demo = true;
                    case "--simulate" -> options.simulate = Integer.parseInt(require(args, ++i, arg));
                    case "--seed" -> options.seed = Long.parseLong(require(args, ++i, arg));
                    case "--max-rounds" -> options.maxRounds = Integer.parseInt(require(args, ++i, arg));
                    case "--variant" -> options.variant = Variant.fromToken(require(args, ++i, arg));
                    case "--ai" -> options.personality = AiPersonality.fromToken(require(args, ++i, arg));
                    case "--players" -> {
                        String raw = require(args, ++i, arg);
                        for (String name : raw.split(",")) {
                            if (!name.isBlank()) {
                                options.players.add(name.trim());
                            }
                        }
                    }
                    default -> {
                        options.error = "Unknown option: " + arg;
                        return options;
                    }
                }
            } catch (RuntimeException e) {
                options.error = e.getMessage();
                return options;
            }
        }
        return options;
    }

    public static String helpText() {
        return """
                WAR: Grand Tournament

                Usage:
                  ./gradlew run
                  ./gradlew run --args="--simulate 200 --seed 42"
                  ./gradlew run --args="--gui"
                  java -jar build/libs/war-grand-tournament-2.0.0.jar [options]

                Options:
                  --players A,B[,C]   Seat names (2 for classic, 3-6 for melee)
                  --seed N            Deterministic shuffle seed
                  --max-rounds N      Tie-break after N rounds (default 10000)
                  --variant NAME      classic | commander | melee | double | speed
                  --ai NAME           steady | gambler | strategist
                  --simulate N        Run N AI games and print statistics
                  --no-color          Plain-text terminal output
                  --gui               Launch the Swing table
                  --stats             Print saved lifetime stats and exit
                  --demo              Recreate the original Aditya vs Alen auto-match
                  -h, --help          Show this help
                """;
    }

    private static String require(String[] args, int index, String flag) {
        if (index >= args.length) {
            throw new IllegalArgumentException(flag + " requires a value");
        }
        return args[index];
    }
}
