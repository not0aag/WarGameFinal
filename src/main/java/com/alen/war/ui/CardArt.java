package com.alen.war.ui;

import com.alen.war.model.Card;
import com.alen.war.model.WarCard;

import java.util.ArrayList;
import java.util.List;

/**
 * Multi-line Unicode card faces that can be printed side by side.
 */
public final class CardArt {

    private CardArt() {}

    public static List<String> face(Card card, boolean unicode) {
        String rank = card.rank().label();
        String suit = unicode ? card.suit().symbol() : card.suit().displayName().substring(0, 1);
        String left = padRank(rank, true);
        String right = padRank(rank, false);
        List<String> lines = new ArrayList<>();
        lines.add("┌─────────┐");
        lines.add("│" + left + "       │");
        lines.add("│         │");
        lines.add("│    " + suit + "    │");
        lines.add("│         │");
        lines.add("│       " + right + "│");
        lines.add("└─────────┘");
        return lines;
    }

    public static List<String> back(boolean unicode) {
        String fill = unicode ? "░" : "#";
        List<String> lines = new ArrayList<>();
        lines.add("┌─────────┐");
        lines.add("│" + fill.repeat(9) + "│");
        lines.add("│" + fill.repeat(9) + "│");
        lines.add("│" + fill.repeat(9) + "│");
        lines.add("│" + fill.repeat(9) + "│");
        lines.add("│" + fill.repeat(9) + "│");
        lines.add("└─────────┘");
        return lines;
    }

    public static String renderRow(List<WarCard> cards, Ansi ansi, boolean unicode) {
        if (cards == null || cards.isEmpty()) {
            return "";
        }
        List<List<String>> faces = new ArrayList<>();
        for (WarCard card : cards) {
            faces.add(card.faceUp() ? face(card.card(), unicode) : back(unicode));
        }
        StringBuilder sb = new StringBuilder();
        int height = faces.get(0).size();
        for (int row = 0; row < height; row++) {
            for (int i = 0; i < faces.size(); i++) {
                if (i > 0) {
                    sb.append(' ');
                }
                String line = faces.get(i).get(row);
                WarCard card = cards.get(i);
                if (card.faceUp() && card.card().suit().isRed()) {
                    sb.append(ansi.red(line));
                } else if (card.faceUp()) {
                    sb.append(ansi.bold(line));
                } else {
                    sb.append(ansi.dim(line));
                }
            }
            sb.append('\n');
        }
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            String label = cards.get(i).ownerName();
            if (label.length() > 11) {
                label = label.substring(0, 11);
            }
            sb.append(String.format("%-11s", label));
        }
        sb.append('\n');
        return sb.toString();
    }

    public static String progressBar(int count, int total, int width, Ansi ansi) {
        int filled = total <= 0 ? 0 : (int) Math.round(width * (count / (double) total));
        filled = Math.max(0, Math.min(width, filled));
        String bar = "█".repeat(filled) + "░".repeat(width - filled);
        return ansi.cyan(bar) + " " + count;
    }

    private static String padRank(String rank, boolean left) {
        if (rank.length() == 1) {
            return left ? rank + " " : " " + rank;
        }
        return rank;
    }
}
