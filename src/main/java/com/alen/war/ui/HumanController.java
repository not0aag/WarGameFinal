package com.alen.war.ui;

import com.alen.war.control.BattleView;
import com.alen.war.control.PlayerController;
import com.alen.war.engine.Ability;

import java.util.Scanner;
import java.util.function.Consumer;

/**
 * Interactive War Commander choices. Classic matches never ask.
 */
public final class HumanController implements PlayerController {

    private final String name;
    private final Scanner scanner;
    private final Consumer<String> out;
    private final boolean abilitiesEnabled;

    public HumanController(String name, Scanner scanner, Consumer<String> out, boolean abilitiesEnabled) {
        this.name = name;
        this.scanner = scanner;
        this.out = out;
        this.abilitiesEnabled = abilitiesEnabled;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean human() {
        return true;
    }

    @Override
    public Ability chooseAbility(BattleView view) {
        if (!abilitiesEnabled) {
            return Ability.NONE;
        }
        out.accept("Your top card: " + (view.selfTopCard() == null ? "(none)" : view.selfTopCard()));
        out.accept("Charges — Scout: " + view.remainingCharges().getOrDefault(Ability.SCOUT, 0)
                + "  Swap: " + view.remainingCharges().getOrDefault(Ability.SWAP, 0)
                + "  Shield: " + view.remainingCharges().getOrDefault(Ability.SHIELD, 0));
        out.accept("Ability? [N]one, [S]cout, S[w]ap, S[h]ield");
        String line = readLine();
        Ability chosen = parse(line);
        if (chosen != Ability.NONE && view.remainingCharges().getOrDefault(chosen, 0) <= 0) {
            out.accept("No charges left for " + chosen.displayName() + ". Playing normally.");
            return Ability.NONE;
        }
        return chosen;
    }

    @Override
    public Ability afterScout(BattleView view, Ability planned) {
        if (view.scoutedOpponentCard() != null) {
            out.accept("Scout reveals: opponent will play " + view.scoutedOpponentCard());
        }
        out.accept("Follow up? [N]one, S[w]ap, S[h]ield");
        Ability chosen = parse(readLine());
        if (chosen == Ability.SCOUT) {
            return Ability.NONE;
        }
        if (chosen != Ability.NONE && view.remainingCharges().getOrDefault(chosen, 0) <= 0) {
            return Ability.NONE;
        }
        return chosen;
    }

    private Ability parse(String line) {
        if (line == null || line.isBlank()) {
            return Ability.NONE;
        }
        return switch (line.trim().toLowerCase()) {
            case "s", "scout" -> Ability.SCOUT;
            case "w", "swap" -> Ability.SWAP;
            case "h", "shield" -> Ability.SHIELD;
            default -> Ability.NONE;
        };
    }

    private String readLine() {
        if (!scanner.hasNextLine()) {
            return "";
        }
        return scanner.nextLine();
    }
}
