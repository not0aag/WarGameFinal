package com.alen.war;

import com.alen.war.cli.CliOptions;
import com.alen.war.stats.StatsStore;
import com.alen.war.ui.Ansi;
import com.alen.war.ui.SwingWarGui;
import com.alen.war.ui.TerminalApp;

/**
 * Entry point. With no flags, opens the interactive terminal menu.
 * {@code --gui} launches the Swing table; {@code --simulate} runs the stats lab.
 */
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        CliOptions options = CliOptions.parse(args);
        StatsStore store = new StatsStore();
        if (options.gui && options.error == null && !options.help) {
            SwingWarGui.launchAndWait(store);
            return;
        }
        Ansi ansi = Ansi.detect(options.noColor);
        new TerminalApp(ansi, store).run(options);
    }
}
