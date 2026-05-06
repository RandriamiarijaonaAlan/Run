package com.course.app;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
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
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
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
            cars.add(new Car("Voiture A", 15.0, 180.0, 10.0));
        }

        RaceState state = new RaceState(cars);
        JFrame frame = new JFrame("RUN 3334");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        RacePanel racePanel = new RacePanel(state);
        frame.add(racePanel, BorderLayout.CENTER);

        JLabel chronoLabel = new JLabel(formatChrono(state.raceTimeMs));
        chronoLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        chronoLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JButton startButton = new JButton("Start");
        JButton stopButton = new JButton("Stop");
        JButton resetButton = new JButton("Reset");
        JButton accelButton = new JButton("Accelerer");
        JButton nitroButton = new JButton("Nitro (A)");

        // DefaultTableModel speedModel = new DefaultTableModel(
        //         new Object[] { "Voiture", "Vitesse (km/h)", "Vitesse max" }, 0) {
        //     @Override
        //     public boolean isCellEditable(int row, int column) {
        //         return false;
        //     }
        // };
        // for (Car car : state.cars) {
        //     speedModel.addRow(new Object[] { car.name, "0", String.format("%.0f", car.maxSpeedKmh) });
        // }
        // JTable speedTable = new JTable(speedModel);
        // speedTable.setRowHeight(22);
        // JScrollPane speedScroll = new JScrollPane(speedTable);
        // speedScroll.setPreferredSize(new Dimension(280, 120));

        JTextArea finishArea = new JTextArea(5, 18);
        finishArea.setEditable(false);
        finishArea.setLineWrap(true);
        finishArea.setWrapStyleWord(true);
        finishArea.setText("Temps d arrivee:\n");

        JPanel leftPanel = new JPanel();
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.add(chronoLabel);

        JPanel buttonsPanel = new JPanel();
        buttonsPanel.add(startButton);
        buttonsPanel.add(stopButton);
        buttonsPanel.add(resetButton);
        leftPanel.add(buttonsPanel);

        JPanel accelPanel = new JPanel();
        accelPanel.add(accelButton);
        accelPanel.add(nitroButton);
        leftPanel.add(accelPanel);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(leftPanel, BorderLayout.WEST);
        // bottomPanel.add(speedScroll, BorderLayout.CENTER);

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.add(new JScrollPane(finishArea), BorderLayout.CENTER);
        bottomPanel.add(rightPanel, BorderLayout.EAST);

        frame.add(bottomPanel, BorderLayout.SOUTH);

        startButton.addActionListener(event -> {
            state.raceTimeMs = CHRONO_START_MS;
            state.chronoRunning = true;
            state.finishedTimes.clear();
            for (Car car : state.cars) {
                car.reset();
            }
            finishArea.setText("Arrivee a:\n");
        });

        stopButton.addActionListener(event -> state.chronoRunning = false);

        resetButton.addActionListener(event -> {
            state.raceTimeMs = CHRONO_START_MS;
            state.chronoRunning = false;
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

        nitroButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                state.nitroRequested = true;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                state.nitroRequested = false;
            }
        });

        Timer timer = new Timer(16, event -> {
            state.tick();
            chronoLabel.setText(formatChrono(state.raceTimeMs));
            // updateSpeedTable(state, speedModel);
            updateFinishArea(state, finishArea);
            racePanel.repaint();
        });
        timer.start();

        frame.setSize(900, 600);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_A, 0, false), "nitroPressed");
        frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_A, 0, true), "nitroReleased");
        frame.getRootPane().getActionMap().put("nitroPressed", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                state.nitroRequested = true;
            }
        });
        frame.getRootPane().getActionMap().put("nitroReleased", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                state.nitroRequested = false;
            }
        });
    }

    private static void updateFinishArea(RaceState state, JTextArea finishArea) {
        if (state.finishedTimes.isEmpty()) {
            return;
        }
        StringBuilder builder = new StringBuilder("Arrivee a:\n");
        for (String entry : state.finishedTimes) {
            builder.append(entry).append("\n");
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
                double nitroKg = (parts.length >= 4) ? Double.parseDouble(parts[3].trim()) : 10.0;
                cars.add(new Car(name, accel, maxSpeed, nitroKg));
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
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(900, 480));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int margin = 60;
            int trackY = 50;
            int finishX = width - margin;

            g2.setColor(Color.DARK_GRAY);
            g2.setStroke(new BasicStroke(3f));
            g2.drawLine(margin, trackY, finishX, trackY);
            g2.drawLine(finishX, trackY - 15, finishX, trackY + 15);
            g2.drawString("400m", finishX - 20, trackY - 20);

            int laneHeight = 28;
            int carY = trackY + 30;
            for (int i = 0; i < state.cars.size(); i++) {
                Car car = state.cars.get(i);
                int laneY = carY + i * laneHeight;
                int carX = margin + (int) ((car.positionMeters / TRACK_DISTANCE_METERS) * (finishX - margin));
                g2.setColor(car.color);
                g2.fillRoundRect(carX - 10, laneY - 8, 26, 16, 6, 6);
                g2.setColor(Color.BLACK);
                g2.drawString(car.name , margin -10, laneY + 18);
                g2.setColor(new Color(220, 220, 220));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(margin, laneY + 10, finishX, laneY + 10);
            }
            // drawSpeedometer(g2, width / 2, height / 2 + 10, 120, state.getLeadCar());

            int infoX = margin + 20;
            int infoY = height - 160;
            int spacing = 160;
            for (Car c : state.cars) {
                drawSpeedometer(g2, infoX, infoY, 70, c);
                infoX += spacing;
            }

            g2.dispose();
        }

        private void drawSpeedometer(Graphics2D g2, int centerX, int centerY, int radius, Car car) {
            g2.setColor(new Color(230, 230, 230));
            g2.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
            

            double speedKmh = car == null ? 0.0 : car.getSpeedKmh();
            double maxKmh = car == null ? 1.0 : car.maxSpeedKmh;
            double ratio = Math.min(1.0, speedKmh / maxKmh);
            double angle = Math.toRadians(225 - ratio * 270.0);
            int needleLength = (int) (radius * 0.75);
            int needleX = centerX + (int) (needleLength * Math.cos(angle));
            int needleY = centerY - (int) (needleLength * Math.sin(angle));

            g2.setColor(Color.RED);
            g2.setStroke(new BasicStroke(3f));
            g2.drawLine(centerX, centerY, needleX, needleY);

            g2.setColor(Color.BLACK);
            g2.setFont(new Font("SansSerif", Font.BOLD, 18));
            String text = String.format("%.0f km/h", speedKmh);
            int textWidth = g2.getFontMetrics().stringWidth(text);
            g2.drawString(text, centerX - textWidth / 2, centerY + radius + 24);
            g2.drawString(car.name, centerX - textWidth / 2, centerY + radius + 50);

            // Jauge de nitro à droite
            int nitroX = centerX + radius + 35;
            int nitroY = centerY - 40;
            int nitroWidth = 20;
            int nitroHeight = 80;
            g2.setColor(new Color(200, 200, 200));
            g2.fillRect(nitroX, nitroY, nitroWidth, nitroHeight);
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(nitroX, nitroY, nitroWidth, nitroHeight);

            double nitroRatio = car.nitrKg / car.nitrMaxKg;
            int nitroFillHeight = (int) (nitroHeight * nitroRatio);
            g2.setColor(car.nitrActive ? new Color(255, 100, 0) : new Color(0, 200, 100));
            g2.fillRect(nitroX, nitroY + nitroHeight - nitroFillHeight, nitroWidth, nitroFillHeight);

            g2.setColor(Color.BLACK);
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            String nitroText = String.format("%.1f", car.nitrKg);
            int nitroTextWidth = g2.getFontMetrics().stringWidth(nitroText);
            g2.drawString(nitroText, nitroX + nitroWidth / 2 - nitroTextWidth / 2, nitroY - 5);
        }
    }

    private static final class RaceState {
        private final List<Car> cars;
        private final List<String> finishedTimes = new ArrayList<>();
        private boolean accelerating;
        private boolean nitroRequested;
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

                // Gestion du nitro
                if (nitroRequested && car.nitrKg > 0) {
                    car.nitrActive = true;
                    car.nitrKg -= car.nitrConsumptionKgPerMin * dt / 60.0;
                    if (car.nitrKg < 0) {
                        car.nitrKg = 0;
                    }
                } else {
                    car.nitrActive = false;
                }

                // Accélération
                double currentAccel = car.accelMps2;
                if (car.nitrActive) {
                    currentAccel += car.nitrBoostMps2;
                }

                if (accelerating || car.nitrActive) {
                    car.speedMps = Math.min(car.maxSpeedMps, car.speedMps + currentAccel * dt);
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
        private final double nitrMaxKg;
        private final double nitrConsumptionKgPerMin = 1.2;
        private final double nitrBoostMps2 = 20.0;
        private final Color color;
        private double positionMeters;
        private double speedMps;
        private double nitrKg;
        private boolean nitrActive;
        private boolean finished;

        private Car(String name, double accelKmhPerSec, double maxSpeedKmh, double nitrMaxKg) {
            this.name = name;
            this.accelMps2 = accelKmhPerSec * (1000.0 / 3600.0);
            this.maxSpeedMps = maxSpeedKmh * (1000.0 / 3600.0);
            this.maxSpeedKmh = maxSpeedKmh;
            this.nitrMaxKg = nitrMaxKg;
            this.nitrKg = nitrMaxKg;
            this.color = pickColor(name);
        }

        private void reset() {
            positionMeters = 0.0;
            speedMps = 0.0;
            nitrKg = nitrMaxKg;
            nitrActive = false;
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
