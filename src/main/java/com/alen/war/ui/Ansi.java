package com.alen.war.ui;

/**
 * ANSI styling with a plain-text fallback for {@code NO_COLOR}, {@code --no-color},
 * dumb terminals, and non-TTY output.
 */
public final class Ansi {

    public static final String RESET = "\u001B[0m";
    public static final String BOLD = "\u001B[1m";
    public static final String DIM = "\u001B[2m";
    public static final String RED = "\u001B[31m";
    public static final String GREEN = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE = "\u001B[34m";
    public static final String MAGENTA = "\u001B[35m";
    public static final String CYAN = "\u001B[36m";
    public static final String WHITE = "\u001B[37m";
    public static final String BRIGHT_RED = "\u001B[91m";
    public static final String BRIGHT_YELLOW = "\u001B[93m";
    public static final String BRIGHT_CYAN = "\u001B[96m";

    private final boolean enabled;

    public Ansi(boolean enabled) {
        this.enabled = enabled;
    }

    public static Ansi detect(boolean forcePlain) {
        if (forcePlain) {
            return new Ansi(false);
        }
        if (System.getenv("NO_COLOR") != null) {
            return new Ansi(false);
        }
        String term = System.getenv("TERM");
        if (term != null && term.equalsIgnoreCase("dumb")) {
            return new Ansi(false);
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win") && System.getenv("WT_SESSION") == null && System.getenv("ANSICON") == null
                && System.console() == null) {
            return new Ansi(false);
        }
        boolean tty = System.console() != null;
        return new Ansi(tty || Boolean.parseBoolean(System.getenv().getOrDefault("WAR_FORCE_COLOR", "false")));
    }

    public boolean enabled() {
        return enabled;
    }

    public String paint(String code, String text) {
        if (!enabled) {
            return text;
        }
        return code + text + RESET;
    }

    public String bold(String text) {
        return paint(BOLD, text);
    }

    public String dim(String text) {
        return paint(DIM, text);
    }

    public String red(String text) {
        return paint(BRIGHT_RED, text);
    }

    public String green(String text) {
        return paint(GREEN, text);
    }

    public String yellow(String text) {
        return paint(BRIGHT_YELLOW, text);
    }

    public String cyan(String text) {
        return paint(BRIGHT_CYAN, text);
    }

    public String magenta(String text) {
        return paint(MAGENTA, text);
    }

    public String blue(String text) {
        return paint(BLUE, text);
    }
}
