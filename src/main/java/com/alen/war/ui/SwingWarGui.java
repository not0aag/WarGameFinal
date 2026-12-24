package com.alen.war.ui;

import com.alen.war.control.AiPersonality;
import com.alen.war.engine.GameResult;
import com.alen.war.engine.Variant;
import com.alen.war.engine.WarEvent;
import com.alen.war.engine.WarGame;
import com.alen.war.engine.WarRules;
import com.alen.war.mode.MatchFactory;
import com.alen.war.model.WarCard;
import com.alen.war.stats.StatsStore;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/**
 * Optional Swing table: Java2D cards, next-round / auto / speed controls, and a live log.
 */
public final class SwingWarGui {

    private SwingWarGui() {}

    public static void launch(StatsStore store) {
        SwingUtilities.invokeLater(() -> new TableFrame(store).setVisible(true));
    }

    public static void launchAndWait(StatsStore store) {
        TableFrame frame = new TableFrame(store);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }

    private static final class TableFrame extends JFrame {
        private final StatsStore store;
        private final TablePanel table = new TablePanel();
        private final JTextArea log = new JTextArea();
        private final JLabel status = new JLabel("Deal a match to begin.");
        private final JComboBox<Variant> variantBox = new JComboBox<>(Variant.values());
        private final JSlider speed = new JSlider(0, 400, 80);
        private WarGame game;
        private Timer autoTimer;

        TableFrame(StatsStore store) {
            super("WAR: Grand Tournament");
            this.store = store;
            setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            setMinimumSize(new Dimension(920, 640));
            setLocationByPlatform(true);

            log.setEditable(false);
            log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            log.setBackground(new Color(18, 42, 28));
            log.setForeground(new Color(220, 230, 210));

            JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton deal = new JButton("New Match");
            JButton next = new JButton("Next Round");
            JButton auto = new JButton("Auto");
            JButton stop = new JButton("Stop");
            controls.add(new JLabel("Variant"));
            controls.add(variantBox);
            controls.add(deal);
            controls.add(next);
            controls.add(auto);
            controls.add(stop);
            controls.add(new JLabel("Speed"));
            controls.add(speed);

            deal.addActionListener(e -> startMatch());
            next.addActionListener(e -> step());
            auto.addActionListener(e -> startAuto());
            stop.addActionListener(e -> stopAuto());

            JPanel south = new JPanel(new BorderLayout());
            south.add(status, BorderLayout.NORTH);
            south.add(controls, BorderLayout.SOUTH);

            add(table, BorderLayout.CENTER);
            add(new JScrollPane(log), BorderLayout.EAST);
            add(south, BorderLayout.SOUTH);
            log.setPreferredSize(new Dimension(320, 400));
        }

        private void startMatch() {
            stopAuto();
            Variant variant = (Variant) variantBox.getSelectedItem();
            WarRules rules = WarRules.forVariant(variant == null ? Variant.CLASSIC : variant);
            List<MatchFactory.Seat> seats = new ArrayList<>();
            seats.add(new MatchFactory.Seat("You", MatchFactory.SeatKind.AI, AiPersonality.STRATEGIST));
            seats.add(new MatchFactory.Seat("Alen", MatchFactory.SeatKind.AI, AiPersonality.GAMBLER));
            if (rules.variant() == Variant.MULTI_PLAYER) {
                seats.add(new MatchFactory.Seat("Riley", MatchFactory.SeatKind.AI, AiPersonality.STEADY));
            }
            game = MatchFactory.create("Swing War", rules, System.currentTimeMillis(), seats);
            game.addListener(this::onEvent);
            log.setText("");
            game.setup();
            refreshStatus();
            table.repaint();
        }

        private void step() {
            if (game == null || game.isFinished()) {
                return;
            }
            game.playRound();
            refreshStatus();
            table.repaint();
            if (game.isFinished()) {
                stopAuto();
                GameResult result = game.result();
                boolean won = result.winner() != null && "You".equals(result.winner().getName());
                store.stats().recordGame(won, result.roundsPlayed(), result.warsFought(), result.deepestWar(), 0);
                store.save();
            }
        }

        private void startAuto() {
            stopAuto();
            int delay = Math.max(20, 420 - speed.getValue());
            autoTimer = new Timer(delay, e -> step());
            autoTimer.start();
        }

        private void stopAuto() {
            if (autoTimer != null) {
                autoTimer.stop();
                autoTimer = null;
            }
        }

        private void refreshStatus() {
            if (game == null) {
                return;
            }
            StringBuilder sb = new StringBuilder("Round " + game.round() + "   ");
            game.handSizes().forEach((name, count) -> sb.append(name).append(": ").append(count).append("   "));
            status.setText(sb.toString());
        }

        private void onEvent(WarEvent event) {
            if (event instanceof WarEvent.CardsPlayed played) {
                table.show(played.faceUpCards(), false);
            } else if (event instanceof WarEvent.WarDeclared war) {
                table.flashWar();
                append("WAR depth " + war.depth() + " — " + String.join(", ", war.combatants()));
            } else if (event instanceof WarEvent.WarCardsPlayed war) {
                table.show(war.cards(), true);
            } else if (event instanceof WarEvent.RoundWon won) {
                append(won.winnerName() + " wins " + won.pileSize() + " cards");
            } else if (event instanceof WarEvent.GameOver over) {
                append("Winner: " + over.result().winnerName());
            } else if (event instanceof WarEvent.AbilityUsed used) {
                append(used.playerName() + " " + used.ability() + " " + used.detail());
            } else if (event instanceof WarEvent.RoundVoided voided) {
                append("Shield by " + voided.shieldedBy());
            }
        }

        private void append(String line) {
            log.append(line + "\n");
            log.setCaretPosition(log.getDocument().getLength());
        }
    }

    private static final class TablePanel extends JPanel {
        private List<WarCard> cards = List.of();
        private boolean war;
        private boolean flash;

        TablePanel() {
            setBackground(new Color(12, 78, 46));
            setPreferredSize(new Dimension(580, 420));
            setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
            setLayout(new GridLayout(1, 1));
        }

        void show(List<WarCard> cards, boolean war) {
            this.cards = List.copyOf(cards);
            this.war = war;
            repaint();
        }

        void flashWar() {
            flash = true;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (flash || war) {
                g2.setColor(new Color(180, 40, 40, 80));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(getFont().deriveFont(Font.BOLD, 28f));
                g2.drawString("WAR!", 24, 40);
                flash = false;
            }
            int x = 40;
            int y = 80;
            for (WarCard card : cards) {
                drawCard(g2, card, x, y);
                x += 110;
                if (x + 100 > getWidth()) {
                    x = 40;
                    y += 150;
                }
            }
            g2.dispose();
        }

        private void drawCard(Graphics2D g2, WarCard warCard, int x, int y) {
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(x, y, 96, 136, 12, 12);
            g2.setColor(new Color(30, 30, 30));
            g2.drawRoundRect(x, y, 96, 136, 12, 12);
            if (!warCard.faceUp()) {
                g2.setColor(new Color(30, 60, 120));
                g2.fillRoundRect(x + 8, y + 8, 80, 120, 8, 8);
                return;
            }
            boolean red = warCard.card().suit().isRed();
            g2.setColor(red ? new Color(180, 20, 30) : new Color(20, 20, 20));
            g2.setFont(getFont().deriveFont(Font.BOLD, 18f));
            g2.drawString(warCard.card().rank().label(), x + 10, y + 24);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 28f));
            g2.drawString(warCard.card().suit().symbol(), x + 36, y + 78);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
            g2.setColor(new Color(40, 40, 40));
            g2.drawString(warCard.ownerName(), x + 8, y + 128);
        }
    }
}
