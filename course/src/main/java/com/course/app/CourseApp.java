package com.course.app;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

public final class CourseApp {
    private static final int TRACK_DISTANCE_METERS = 400;
    private static final long CHRONO_START_MS = -5000L;

    private CourseApp() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CourseApp::createAndShowUi);
    }

    private static void createAndShowUi() {
        List<Car> cars = loadCars(Path.of("cars.txt"));
        if (cars.isEmpty()) {
            cars.add(new Car("Voiture A", 15.0, 180.0));
        }

        RaceState state = new RaceState(cars);
        JFrame frame = new JFrame("🏎 RACE SIMULATOR");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.setBackground(new Color(26, 28, 34));

        // Top Panel with Chrono and Buttons
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(13, 14, 20));
        topPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, new Color(88, 166, 255)));

        JLabel chronoLabel = new JLabel(formatChrono(state.raceTimeMs));
        chronoLabel.setFont(new Font("Arial", Font.BOLD, 36));
        chronoLabel.setForeground(new Color(88, 166, 255));
        chronoLabel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        chronoLabel.setHorizontalAlignment(JLabel.CENTER);
        topPanel.add(chronoLabel, BorderLayout.CENTER);

        JPanel controlsPanel = new JPanel();
        controlsPanel.setLayout(new BoxLayout(controlsPanel, BoxLayout.X_AXIS));
        controlsPanel.setBackground(new Color(13, 14, 20));
        controlsPanel.setBorder(BorderFactory.createEmptyBorder(12, 15, 12, 15));

        JButton startButton = new JButton("▶ START");
        JButton stopButton = new JButton("⏸ STOP");
        JButton resetButton = new JButton("🔄 RESET");
        JButton accelButton = new JButton("⚡ BOOST");
        
        Color buttonColor = new Color(88, 166, 255);
        Color buttonHoverColor = new Color(120, 190, 255);
        
        for (JButton btn : new JButton[] {startButton, stopButton, resetButton, accelButton}) {
            btn.setFont(new Font("Arial", Font.BOLD, 13));
            btn.setBackground(buttonColor);
            btn.setForeground(Color.WHITE);
            btn.setBorderPainted(false);
            btn.setFocusPainted(false);
            btn.setMargin(new java.awt.Insets(10, 15, 10, 15));
            btn.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            btn.setOpaque(true);
            controlsPanel.add(btn);
            controlsPanel.add(Box.createHorizontalStrut(10));
        }

        topPanel.add(controlsPanel, BorderLayout.EAST);
        frame.add(topPanel, BorderLayout.NORTH);

        // Main Race Panel
        RacePanel racePanel = new RacePanel(state);
        frame.add(racePanel, BorderLayout.CENTER);

        // Right Side Panel - Finish Area
        JTextArea finishArea = new JTextArea(8, 25);
        finishArea.setEditable(false);
        finishArea.setLineWrap(true);
        finishArea.setWrapStyleWord(true);
        finishArea.setFont(new Font("Monospaced", Font.BOLD, 12));
        finishArea.setBackground(new Color(39, 43, 54));
        finishArea.setForeground(new Color(230, 230, 230));
        finishArea.setText("🏁 CLASSEMENT:\n");
        finishArea.setBorder(BorderFactory.createLineBorder(new Color(88, 166, 255), 2));

        JScrollPane scrollPane = new JScrollPane(finishArea);
        scrollPane.setBackground(new Color(39, 43, 54));
        scrollPane.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(88, 166, 255), 2),
            "🏆 RESULTS", 
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 13),
            new Color(88, 166, 255)
        ));

        JPanel rightPanelWrapper = new JPanel(new BorderLayout());
        rightPanelWrapper.setBackground(new Color(26, 28, 34));
        rightPanelWrapper.setBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, new Color(88, 166, 255)));
        rightPanelWrapper.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        rightPanelWrapper.add(scrollPane, BorderLayout.CENTER);
        
        frame.add(rightPanelWrapper, BorderLayout.EAST);

        startButton.addActionListener(event -> {
            state.raceTimeMs = CHRONO_START_MS;
            state.chronoRunning = true;
            state.finishedTimes.clear();
            for (Car car : state.cars) {
                car.reset();
            }
            finishArea.setText("🏆 RÉSULTATS:\n" + "─".repeat(30) + "\n");
        });

        stopButton.addActionListener(event -> state.chronoRunning = false);

        resetButton.addActionListener(event -> {
            state.raceTimeMs = CHRONO_START_MS;
            state.chronoRunning = false;
            state.finishedTimes.clear();
            for (Car car : state.cars) {
                car.reset();
            }
            finishArea.setText("🏆 RÉSULTATS:\n" + "─".repeat(30) + "\n");
        });

        accelButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                state.accelerating = true;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                state.accelerating = false;
            }
        });

        Timer timer = new Timer(16, event -> {
            state.tick();
            chronoLabel.setText(formatChrono(state.raceTimeMs));
            updateFinishArea(state, finishArea);
            racePanel.repaint();
        });
        timer.start();

        frame.setSize(1200, 700);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static void updateFinishArea(RaceState state, JTextArea finishArea) {
        if (state.finishedTimes.isEmpty()) {
            return;
        }
        StringBuilder builder = new StringBuilder("🏆 RÉSULTATS:\n");
        builder.append("═".repeat(30)).append("\n");
        int position = 1;
        for (String entry : state.finishedTimes) {
            builder.append(String.format("🥇%d. %s\n", position, entry));
            position++;
            if (position == 2) builder.setCharAt(builder.length() - position - 2, '🥈');
            if (position == 3) builder.setCharAt(builder.length() - position - 2, '🥉');
        }
        finishArea.setText(builder.toString());
    }

    private static void updateSpeedTable(RaceState state, DefaultTableModel model) {
        for (int i = 0; i < state.cars.size(); i++) {
            Car car = state.cars.get(i);
            model.setValueAt(String.format("%.0f", car.getSpeedKmh()), i, 1);
        }
    }

    private static String formatChrono(long timeMs) {
        long abs = Math.abs(timeMs);
        long seconds = abs / 1000;
        long millis = abs % 1000;
        String sign = timeMs < 0 ? "-" : "";
        return String.format("%s%d:%03d", sign, seconds, millis);
    }

    private static List<Car> loadCars(Path file) {
        List<Car> cars = new ArrayList<>();
        if (!Files.exists(file)) {
            return cars;
        }
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 3) {
                    continue;
                }
                String name = parts[0].trim();
                double accel = Double.parseDouble(parts[1].trim());
                double maxSpeed = Double.parseDouble(parts[2].trim());
                cars.add(new Car(name, accel, maxSpeed));
            }
        } catch (IOException | NumberFormatException ex) {
            ex.printStackTrace();
        }
        return cars;
    }

    private static final class RacePanel extends JPanel {
        private final RaceState state;

        private RacePanel(RaceState state) {
            this.state = state;
            setBackground(new Color(26, 28, 34));
            setPreferredSize(new Dimension(900, 500));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int margin = 80;
            int trackY = 70;
            int finishX = width - margin;

            // Draw modern track background with gradient effect
            g2.setColor(new Color(45, 50, 70));
            g2.fillRect(margin, trackY - 5, finishX - margin, 160);
            
            // Draw gradient effect
            for (int i = 0; i < 10; i++) {
                int alpha = 30 - (i * 3);
                g2.setColor(new Color(88, 166, 255, alpha));
                g2.drawLine(margin + i * 8, trackY - 5, margin + i * 8, trackY + 155);
            }
            
            // Draw start line (modern style)
            g2.setColor(new Color(88, 166, 255));
            g2.setStroke(new BasicStroke(5f));
            g2.drawLine(margin, trackY, margin, trackY + 140);
            g2.setColor(new Color(200, 100, 0));
            g2.setStroke(new BasicStroke(2f));
            for (int i = 0; i < 8; i++) {
                g2.drawLine(margin - 5, trackY + i * 9, margin + 5, trackY + i * 9 + 4);
            }
            
            // Draw finish line (checkered pattern - modern)
            for (int i = 0; i < 10; i++) {
                g2.setColor(i % 2 == 0 ? Color.WHITE : new Color(26, 28, 34));
                g2.fillRect(finishX - 8, trackY + i * 7, 16, 7);
            }
            g2.setColor(new Color(88, 166, 255));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRect(finishX - 8, trackY, 16, 70);
            g2.drawString("400m FINISH", finishX - 45, trackY - 20);
            
            // Draw distance markers
            g2.setColor(new Color(100, 120, 150));
            g2.setFont(new Font("Arial", Font.BOLD, 10));
            for (int dist = 0; dist <= 400; dist += 100) {
                int x = margin + (int) ((dist / 400.0) * (finishX - margin));
                g2.drawLine(x, trackY - 15, x, trackY - 5);
                if (dist > 0 && dist < 400) {
                    String label = (dist + "m");
                    int tw = g2.getFontMetrics().stringWidth(label);
                    g2.drawString(label, x - tw / 2, trackY - 25);
                }
            }

            int laneHeight = 32;
            int carY = trackY + 35;
            
            // Draw cars with modern style
            for (int i = 0; i < state.cars.size(); i++) {
                Car car = state.cars.get(i);
                int laneY = carY + i * laneHeight;
                int carX = margin + (int) ((car.positionMeters / TRACK_DISTANCE_METERS) * (finishX - margin));
                
                // Draw lane background
                g2.setColor(i % 2 == 0 ? new Color(39, 43, 54) : new Color(45, 50, 65));
                g2.fillRect(margin, laneY - 14, finishX - margin, 28);
                
                // Draw lane separator with gradient
                g2.setColor(new Color(70, 80, 100));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(margin, laneY + 14, finishX, laneY + 14);
                
                // Draw car name label
                g2.setColor(new Color(230, 230, 230));
                g2.setFont(new Font("Arial", Font.BOLD, 12));
                g2.drawString(car.name, margin - 70, laneY + 5);
                
                // Draw car with modern design
                g2.setColor(new Color(50, 50, 50, 150));
                g2.fillRoundRect(carX - 12, laneY - 8, 32, 20, 8, 8);
                g2.setColor(car.color);
                g2.fillRoundRect(carX - 12, laneY - 10, 32, 20, 8, 8);
                g2.setColor(new Color(200, 200, 255));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(carX - 12, laneY - 10, 32, 20, 8, 8);
                
                // Draw car speed indicator
                double speedPercent = car.getSpeedKmh() / car.maxSpeedKmh;
                g2.setColor(new Color(88 + (int)(speedPercent * 100), 166, 255));
                g2.fillRect(carX - 10, laneY - 12, (int)(28 * speedPercent), 4);
                
                // Draw finish indicator
                if (car.finished) {
                    g2.setColor(new Color(34, 220, 100));
                    g2.setFont(new Font("Arial", Font.BOLD, 14));
                    g2.drawString("✓ FINISH", carX + 20, laneY + 5);
                }
            }

            // Draw speedometers at bottom
            int infoX = margin + 40;
            int infoY = height - 85;
            int spacing = (finishX - margin - 80) / state.cars.size();
            for (Car c : state.cars) {
                drawModernSpeedometer(g2, infoX, infoY, 50, c);
                infoX += spacing;
            }

            g2.dispose();
        }

        private void drawModernSpeedometer(Graphics2D g2, int centerX, int centerY, int radius, Car car) {
            // Draw speedometer outer circle
            g2.setColor(new Color(50, 55, 70));
            g2.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
            
            // Draw speedometer outer ring
            g2.setColor(new Color(88, 166, 255));
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
            
            // Draw speed increments
            g2.setColor(new Color(150, 170, 200));
            g2.setFont(new Font("Arial", Font.PLAIN, 7));
            for (int i = 0; i <= 10; i++) {
                double angle = Math.toRadians(225 - i * 27.0);
                int x1 = centerX + (int) (radius * 0.80 * Math.cos(angle));
                int y1 = centerY - (int) (radius * 0.80 * Math.sin(angle));
                int x2 = centerX + (int) (radius * 0.92 * Math.cos(angle));
                int y2 = centerY - (int) (radius * 0.92 * Math.sin(angle));
                g2.setColor(new Color(88, 166, 255));
                g2.drawLine(x1, y1, x2, y2);
            }

            double speedKmh = car == null ? 0.0 : car.getSpeedKmh();
            double maxKmh = car == null ? 1.0 : car.maxSpeedKmh;
            double ratio = Math.min(1.0, speedKmh / maxKmh);
            double angle = Math.toRadians(225 - ratio * 270.0);
            int needleLength = (int) (radius * 0.70);
            int needleX = centerX + (int) (needleLength * Math.cos(angle));
            int needleY = centerY - (int) (needleLength * Math.sin(angle));

            // Draw needle
            g2.setColor(new Color(255, 120, 30));
            g2.setStroke(new BasicStroke(3f));
            g2.drawLine(centerX, centerY, needleX, needleY);
            g2.setColor(new Color(255, 120, 30));
            g2.fillOval(centerX - 5, centerY - 5, 10, 10);

            // Draw speed text
            g2.setColor(new Color(88, 166, 255));
            g2.setFont(new Font("Arial", Font.BOLD, 13));
            String text = String.format("%.0f", speedKmh);
            int textWidth = g2.getFontMetrics().stringWidth(text);
            g2.drawString(text, centerX - textWidth / 2, centerY + radius + 5);
            
            // Draw car name
            g2.setColor(new Color(150, 170, 200));
            g2.setFont(new Font("Arial", Font.BOLD, 8));
            int nameWidth = g2.getFontMetrics().stringWidth(car.name);
            g2.drawString(car.name, centerX - nameWidth / 2, centerY + radius + 18);
        }
    }

    private static final class RaceState {
        private final List<Car> cars;
        private final List<String> finishedTimes = new ArrayList<>();
        private boolean accelerating;
        private boolean chronoRunning;
        private long raceTimeMs = CHRONO_START_MS;
        private long lastTickNs = System.nanoTime();

        private RaceState(List<Car> cars) {
            this.cars = cars;
        }

        private void tick() {
            long now = System.nanoTime();
            double dt = (now - lastTickNs) / 1_000_000_000.0;
            lastTickNs = now;

            if (chronoRunning) {
                raceTimeMs += (long) (dt * 1000.0);
            }

            for (Car car : cars) {
                if (car.finished) {
                    continue;
                }
                if (accelerating) {
                    car.speedMps = Math.min(car.maxSpeedMps, car.speedMps + car.accelMps2 * dt);
                }
                car.positionMeters += car.speedMps * dt;
                if (car.positionMeters >= TRACK_DISTANCE_METERS) {
                    car.positionMeters = TRACK_DISTANCE_METERS;
                    car.finished = true;
                    finishedTimes.add(car.name + " : " + formatChrono(raceTimeMs));
                }
            }
        }

        private Car getLeadCar() {
            if (cars.isEmpty()) {
                return null;
            }
            Car lead = cars.get(0);
            for (Car car : cars) {
                if (car.positionMeters > lead.positionMeters) {
                    lead = car;
                }
            }
            return lead;
        }
    }

    private static final class Car {
        private final String name;
        private final double accelMps2;
        private final double maxSpeedMps;
        private final double maxSpeedKmh;
        private final Color color;
        private double positionMeters;
        private double speedMps;
        private boolean finished;

        private Car(String name, double accelKmhPerSec, double maxSpeedKmh) {
            this.name = name;
            this.accelMps2 = accelKmhPerSec * (1000.0 / 3600.0);
            this.maxSpeedMps = maxSpeedKmh * (1000.0 / 3600.0);
            this.maxSpeedKmh = maxSpeedKmh;
            this.color = pickColor(name);
        }

        private void reset() {
            positionMeters = 0.0;
            speedMps = 0.0;
            finished = false;
        }

        private double getSpeedKmh() {
            return speedMps * 3.6;
        }

        private static Color pickColor(String name) {
            int hash = Math.abs(name.hashCode());
            int r = 80 + (hash % 150);
            int g = 80 + ((hash / 7) % 150);
            int b = 80 + ((hash / 13) % 150);
            return new Color(r, g, b);
        }
    }
}
