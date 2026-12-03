package maze;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MazeApp extends JFrame {

    // Daftar map taman (bisa ditambah atau disesuaikan dengan map asli Anda)
    private static final String[][] GARDEN_MAPS = {
            {
                    "###############",
                    "#S..#.....#...#",
                    "#.#.#.###.#.#.#",
                    "#.#...#...#.#.#",
                    "#.#####.###.#.#",
                    "#.....#.....#.#",
                    "###.#.#######.#",
                    "#...#.....#...#",
                    "#.#######.#.###",
                    "#.......#.#...#",
                    "#.#####.#.###.#",
                    "#.#...#...#..E#",
                    "###############"
            },
            {
                    "#################",
                    "#S....#.........#",
                    "#.###.#.#######.#",
                    "#.#...#.....#...#",
                    "#.#.#######.#.###",
                    "#...#.....#.#...#",
                    "#####.###.#.###.#",
                    "#.....#...#.....#",
                    "#.#####.#######.#",
                    "#.#.....#.....#.#",
                    "#.#.#####.###.#.#",
                    "#.........#....E#",
                    "#################"
            }
    };

    private int currentMapIndex = 0;
    private GameState gameState;
    private GardenMazePanel mazePanel;
    private JLabel statusLabel;
    private JLabel moveCounterLabel;

    public MazeApp() {
        initGameLogic(currentMapIndex);

        setTitle("Garden Maze Escape - Reuniting in the Park");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Header Panel bertema alam
        JPanel topPanel = new JPanel(new BorderLayout(12, 0));
        topPanel.setBackground(new Color(46, 90, 54));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        statusLabel = new JLabel("Temui dia di ujung taman! (WASD / Panah)");
        statusLabel.setForeground(new Color(245, 250, 240));
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        topPanel.add(statusLabel, BorderLayout.WEST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightControls.setOpaque(false);

        moveCounterLabel = new JLabel("Langkah: 0");
        moveCounterLabel.setForeground(new Color(210, 240, 200));
        moveCounterLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        moveCounterLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));

        JButton hintBtn = createStyledButton("Hint BFS");
        hintBtn.addActionListener(e -> {
            mazePanel.toggleHint();
            mazePanel.requestFocusInWindow();
        });

        JButton resetBtn = createStyledButton("Ulangi");
        resetBtn.addActionListener(e -> {
            gameState.reset();
            mazePanel.resetVisualState(gameState);
            updateMoveLabel();
            statusLabel.setText("Mulai dari awal! Gunakan WASD / Panah untuk berjalan.");
            mazePanel.requestFocusInWindow();
        });

        JButton nextMapBtn = createStyledButton("Ganti Taman");
        nextMapBtn.addActionListener(e -> {
            currentMapIndex = (currentMapIndex + 1) % GARDEN_MAPS.length;
            initGameLogic(currentMapIndex);
            mazePanel.loadNewMaze(gameState);
            pack();
            setLocationRelativeTo(null);
            updateMoveLabel();
            statusLabel.setText("Taman baru dimuat! Temui dia di garis finish.");
            mazePanel.requestFocusInWindow();
        });

        rightControls.add(moveCounterLabel);
        rightControls.add(hintBtn);
        rightControls.add(resetBtn);
        rightControls.add(nextMapBtn);
        topPanel.add(rightControls, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        // Panel Utama Game
        mazePanel = new GardenMazePanel(gameState);
        add(mazePanel, BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        mazePanel.requestFocusInWindow();
    }

    private void initGameLogic(int mapIdx) {
        Maze maze = new Maze(GARDEN_MAPS[mapIdx]);
        this.gameState = new GameState(maze, new BfsFinder());
    }

    private void updateMoveLabel() {
        moveCounterLabel.setText("Langkah: " + gameState.moves());
    }

    private JButton createStyledButton(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(new Color(232, 245, 224));
        btn.setForeground(new Color(34, 70, 40));
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(140, 190, 130), 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        return btn;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MazeApp::new);
    }

    // =========================================================================
    // PANEL RENDERING TEMA TAMAN & ANIMASI 2D (MURNI UI LAYER)
    // =========================================================================
    private class GardenMazePanel extends JPanel {
        private GameState state;
        private final int TILE_SIZE = 44;

        // State Visual & Animasi Pemain
        private double visualRow;
        private double visualCol;
        private double startRow, startCol;
        private double targetRow, targetCol;

        // Timer Loop ~60 FPS
        private final Timer animTimer;
        private long lastTick = System.nanoTime();

        // 1. Efek Loncat-Loncat saat berjalan
        private boolean isHopping = false;
        private double hopProgress = 0.0;
        private int facingDir = 1; // 1 = kanan, -1 = kiri

        // 2. Efek Terjatuh ke Semak (Bush Bump / Fall)
        private boolean isFallingInBush = false;
        private double bushFallProgress = 0.0;
        private int bumpDirRow = 0;
        private int bumpDirCol = 0;

        // 3. Efek Bersatu di Garis Finish
        private boolean isReunited = false;
        private double reunionProgress = 0.0;
        private double idleWaveTime = 0.0;

        // Hint Path (menggunakan state.route() dari BfsFinder)
        private boolean showHint = false;

        // Sistem Partikel (Daun terbang saat nabrak bush & Hati saat finish)
        private final List<Particle> particles = new ArrayList<>();
        private final Random rand = new Random();

        public GardenMazePanel(GameState state) {
            this.state = state;
            syncPositionImmediate();
            updatePreferredSize();
            setFocusable(true);

            // Kontrol Keyboard
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (isReunited)
                        return;

                    int dRow = 0, dCol = 0;
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_W:
                        case KeyEvent.VK_UP:
                            dRow = -1;
                            break;
                        case KeyEvent.VK_S:
                        case KeyEvent.VK_DOWN:
                            dRow = 1;
                            break;
                        case KeyEvent.VK_A:
                        case KeyEvent.VK_LEFT:
                            dCol = -1;
                            facingDir = -1;
                            break;
                        case KeyEvent.VK_D:
                        case KeyEvent.VK_RIGHT:
                            dCol = 1;
                            facingDir = 1;
                            break;
                        default:
                            return;
                    }
                    processPlayerInput(dRow, dCol);
                }
            });

            // Klik panel untuk memastikan fokus keyboard aktif
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    requestFocusInWindow();
                }
            });

            // Loop Animasi 60 FPS
            animTimer = new Timer(16, e -> {
                long now = System.nanoTime();
                double dt = (now - lastTick) / 1_000_000_000.0;
                lastTick = now;
                updateAnimations(dt);
                repaint();
            });
            animTimer.start();
        }

        private void updatePreferredSize() {
            int rows = state.maze().height();
            int cols = state.maze().width();
            setPreferredSize(new Dimension(cols * TILE_SIZE, rows * TILE_SIZE));
        }

        public void loadNewMaze(GameState newState) {
            this.state = newState;
            updatePreferredSize();
            resetVisualState(newState);
        }

        public void resetVisualState(GameState currentState) {
            this.state = currentState;
            this.isHopping = false;
            this.isFallingInBush = false;
            this.isReunited = false;
            this.reunionProgress = 0.0;
            this.showHint = false;
            this.particles.clear();
            syncPositionImmediate();
            repaint();
        }

        public void toggleHint() {
            this.showHint = !this.showHint;
        }

        private void syncPositionImmediate() {
            this.visualRow = state.player().row();
            this.visualCol = state.player().col();
            this.startRow = this.targetRow = this.visualRow;
            this.startCol = this.targetCol = this.visualCol;
        }

        private void processPlayerInput(int dRow, int dCol) {
            int prevRow = state.player().row();
            int prevCol = state.player().col();

            // Panggil method move(dr, dc) dari GameState asli
            boolean moved = state.move(dRow, dCol);
            updateMoveLabel();

            if (moved) {
                // Berhasil melangkah -> Mulai animasi loncat!
                startRow = visualRow;
                startCol = visualCol;
                targetRow = state.player().row();
                targetCol = state.player().col();
                isHopping = true;
                hopProgress = 0.0;
                isFallingInBush = false;

                // Cek kemenangan via state.won()
                if (state.won()) {
                    isReunited = true;
                    reunionProgress = 0.0;
                    statusLabel.setText("Yeay! Mereka bersatu di taman dalam " + state.moves() + " langkah!");
                    spawnReunionHearts(
                            targetCol * TILE_SIZE + TILE_SIZE / 2.0,
                            targetRow * TILE_SIZE + TILE_SIZE / 2.0);
                }
            } else if (!state.won()) {
                // move() mengembalikan false -> Menabrak semak-semak (bush)!
                isFallingInBush = true;
                bushFallProgress = 0.0;
                bumpDirRow = dRow;
                bumpDirCol = dCol;
                statusLabel.setText("Aduh! Terjatuh ke dalam semak-semak!");

                double px = (prevCol + dCol * 0.45) * TILE_SIZE + TILE_SIZE / 2.0;
                double py = (prevRow + dRow * 0.45) * TILE_SIZE + TILE_SIZE / 2.0;
                spawnLeafParticles(px, py, 10);
            }
        }

        private void updateAnimations(double dt) {
            idleWaveTime += dt * 4.0;

            // Update Animasi Loncat (Hop)
            if (isHopping) {
                hopProgress += dt * 6.5;
                if (hopProgress >= 1.0) {
                    hopProgress = 1.0;
                    isHopping = false;
                }
                double ease = 1 - Math.pow(1 - hopProgress, 2);
                visualRow = startRow + (targetRow - startRow) * ease;
                visualCol = startCol + (targetCol - startCol) * ease;
            }

            // Update Animasi Terjatuh ke Bush
            if (isFallingInBush) {
                bushFallProgress += dt * 2.8;
                if (bushFallProgress >= 1.0) {
                    bushFallProgress = 0.0;
                    isFallingInBush = false;
                    if (!isReunited) {
                        statusLabel.setText("Bangkit lagi! Cari jalan setapak yang terbuka.");
                    }
                }
            }

            // Update Animasi Bersatu di Finish
            if (isReunited) {
                if (reunionProgress < 1.0) {
                    reunionProgress = Math.min(1.0, reunionProgress + dt * 1.5);
                }
                if (rand.nextDouble() < 0.15) {
                    double gx = state.maze().exit().col() * TILE_SIZE + TILE_SIZE / 2.0
                            + (rand.nextDouble() - 0.5) * 24;
                    double gy = state.maze().exit().row() * TILE_SIZE + TILE_SIZE / 3.0;
                    spawnSingleHeart(gx, gy);
                }
            }

            // Update Partikel
            for (int i = particles.size() - 1; i >= 0; i--) {
                Particle p = particles.get(i);
                p.update(dt);
                if (p.life <= 0) {
                    particles.remove(i);
                }
            }
        }

        private void spawnLeafParticles(double x, double y, int count) {
            for (int i = 0; i < count; i++) {
                double angle = rand.nextDouble() * Math.PI * 2;
                double speed = 30 + rand.nextDouble() * 60;
                Color leafColor = rand.nextBoolean() ? new Color(56, 142, 60) : new Color(102, 187, 106);
                particles.add(new Particle(x, y, Math.cos(angle) * speed, Math.sin(angle) * speed - 20, 0.7, leafColor,
                        false));
            }
        }

        private void spawnReunionHearts(double x, double y) {
            for (int i = 0; i < 16; i++) {
                spawnSingleHeart(x + (rand.nextDouble() - 0.5) * 30, y + (rand.nextDouble() - 0.5) * 20);
            }
        }

        private void spawnSingleHeart(double x, double y) {
            double vx = (rand.nextDouble() - 0.5) * 25;
            double vy = -25 - rand.nextDouble() * 35;
            Color heartColor = rand.nextBoolean() ? new Color(233, 30, 99) : new Color(255, 82, 119);
            particles.add(new Particle(x, y, vx, vy, 1.4, heartColor, true));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Maze maze = state.maze();
            int rows = maze.height();
            int cols = maze.width();

            // 1. Gambar Lantai Rumput Taman
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    int x = c * TILE_SIZE;
                    int y = r * TILE_SIZE;

                    boolean alt = (r + c) % 2 == 0;
                    g2.setColor(alt ? new Color(165, 214, 130) : new Color(154, 205, 119));
                    g2.fillRect(x, y, TILE_SIZE, TILE_SIZE);

                    if (maze.open(new Cell(r, c))) {
                        drawGrassTuft(g2, x, y, r, c);
                    }
                }
            }

            // 2. Gambar Hint Jalur BFS dari state.route()
            if (showHint && !isReunited) {
                drawHintPath(g2);
            }

            // 3. Gambar Dekorasi Garis Finish (Garden Arch)
            Cell exitCell = maze.exit();
            int goalR = exitCell.row();
            int goalC = exitCell.col();
            drawGoalGardenArch(g2, goalC * TILE_SIZE, goalR * TILE_SIZE);

            // 4. Gambar Dinding (!maze.open(cell)) sebagai Semak-Semak (Bush)
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (!maze.open(new Cell(r, c))) {
                        drawBushWall(g2, c * TILE_SIZE, r * TILE_SIZE, r, c);
                    }
                }
            }

            // 5. Gambar Karakter Perempuan (Menunggu di Exit) & Laki-laki (Player)
            double girlBaseX = goalC * TILE_SIZE + TILE_SIZE / 2.0;
            double girlBaseY = goalR * TILE_SIZE + TILE_SIZE / 2.0;

            double boyBaseX = visualCol * TILE_SIZE + TILE_SIZE / 2.0;
            double boyBaseY = visualRow * TILE_SIZE + TILE_SIZE / 2.0;

            if (isReunited) {
                double offset = 7.5 * reunionProgress;
                double bounce = Math.abs(Math.sin(idleWaveTime * 1.5)) * 3.0;
                drawGirlCharacter(g2, girlBaseX + offset, girlBaseY - bounce, true);
                drawBoyCharacter(g2, girlBaseX - offset, girlBaseY - bounce, 0, 0, true);
            } else {
                drawGirlCharacter(g2, girlBaseX, girlBaseY, false);

                double jumpHeight = isHopping ? Math.sin(hopProgress * Math.PI) * 12.0 : 0.0;

                double fallOffsetX = 0, fallOffsetY = 0, fallAngle = 0;
                if (isFallingInBush) {
                    double impulse = Math.sin(bushFallProgress * Math.PI);
                    fallOffsetX = bumpDirCol * impulse * 14.0;
                    fallOffsetY = bumpDirRow * impulse * 14.0;
                    fallAngle = impulse * Math.toRadians(65) * (bumpDirCol != 0 ? bumpDirCol : facingDir);
                }

                drawBoyCharacter(g2, boyBaseX + fallOffsetX, boyBaseY + fallOffsetY, jumpHeight, fallAngle, false);
            }

            // 6. Gambar Partikel (Daun terbang / Hati cinta)
            for (Particle p : particles) {
                p.draw(g2);
            }

            g2.dispose();
        }

        private void drawGrassTuft(Graphics2D g2, int x, int y, int r, int c) {
            g2.setColor(new Color(124, 179, 92));
            int hash = (r * 31 + c * 17) % 10;
            int gx = x + 10 + (hash * 2);
            int gy = y + 14 + (hash % 5) * 4;
            g2.drawLine(gx, gy, gx - 2, gy - 4);
            g2.drawLine(gx, gy, gx + 2, gy - 4);

            if (hash == 3 || hash == 7) {
                g2.setColor(Color.WHITE);
                g2.fillOval(x + 28, y + 28, 4, 4);
                g2.setColor(new Color(255, 213, 79));
                g2.fillOval(x + 29, y + 29, 2, 2);
            }
        }

        private void drawBushWall(Graphics2D g2, int x, int y, int r, int c) {
            g2.setColor(new Color(45, 85, 40, 110));
            g2.fillOval(x + 2, y + 6, TILE_SIZE - 4, TILE_SIZE - 4);

            g2.setColor(new Color(34, 102, 46));
            g2.fillOval(x + 2, y + 2, TILE_SIZE - 4, TILE_SIZE - 6);
            g2.fillOval(x, y + 8, TILE_SIZE / 2 + 4, TILE_SIZE / 2 + 4);
            g2.fillOval(x + TILE_SIZE / 2 - 4, y + 8, TILE_SIZE / 2 + 4, TILE_SIZE / 2 + 4);

            g2.setColor(new Color(56, 142, 60));
            g2.fillOval(x + 5, y + 4, TILE_SIZE - 10, TILE_SIZE - 12);
            g2.fillOval(x + 3, y + 10, TILE_SIZE / 2, TILE_SIZE / 2);
            g2.fillOval(x + TILE_SIZE / 2 - 3, y + 10, TILE_SIZE / 2, TILE_SIZE / 2);

            g2.setColor(new Color(102, 187, 106));
            g2.fillOval(x + 10, y + 6, TILE_SIZE - 20, 12);

            if ((r + c) % 3 == 0) {
                g2.setColor(new Color(244, 143, 177));
                g2.fillOval(x + 11, y + 16, 5, 5);
                g2.fillOval(x + 27, y + 21, 5, 5);
            }
        }

        private void drawGoalGardenArch(Graphics2D g2, int x, int y) {
            g2.setColor(new Color(255, 224, 230, 180));
            g2.fillOval(x + 4, y + 6, TILE_SIZE - 8, TILE_SIZE - 10);

            Stroke old = g2.getStroke();
            g2.setColor(new Color(121, 85, 72));
            g2.setStroke(new BasicStroke(3f));
            g2.drawArc(x + 5, y + 2, TILE_SIZE - 10, TILE_SIZE - 4, 0, 180);
            g2.setStroke(old);
        }

        private void drawBoyCharacter(Graphics2D g2, double cx, double cy, double jumpHeight, double angleRad,
                boolean happyReunited) {
            double shadowScale = Math.max(0.45, 1.0 - (jumpHeight / 22.0));
            g2.setColor(new Color(20, 50, 20, 95));
            int sw = (int) (20 * shadowScale);
            int sh = (int) (8 * shadowScale);
            g2.fillOval((int) (cx - sw / 2.0), (int) (cy + 12 - sh / 2.0), sw, sh);

            Graphics2D pg = (Graphics2D) g2.create();
            pg.translate(cx, cy - jumpHeight);
            pg.rotate(angleRad);

            pg.setColor(new Color(40, 75, 130));
            int legSwing = isHopping ? (int) (Math.sin(hopProgress * Math.PI) * 3) : 0;
            pg.fillRoundRect(-6, 4 - legSwing, 5, 9, 3, 3);
            pg.fillRoundRect(1, 4 + legSwing, 5, 9, 3, 3);

            pg.setColor(new Color(33, 150, 243));
            pg.fillRoundRect(-8, -6, 16, 12, 6, 6);

            pg.setColor(new Color(255, 213, 180));
            if (happyReunited) {
                pg.fillOval(6, -4, 7, 4);
            } else {
                pg.fillOval(-10, -4, 4, 7);
                pg.fillOval(6, -4, 4, 7);
            }

            pg.setColor(new Color(255, 218, 185));
            pg.fillOval(-8, -19, 16, 15);

            pg.setColor(new Color(62, 39, 35));
            pg.fillArc(-9, -20, 18, 12, 0, 180);
            pg.fillOval(-8, -19, 6, 5);

            pg.setColor(Color.DARK_GRAY);
            int eyeOffset = facingDir * 2;
            pg.fillOval(-4 + eyeOffset, -13, 2, 3);
            pg.fillOval(2 + eyeOffset, -13, 2, 3);

            pg.dispose();
        }

        private void drawGirlCharacter(Graphics2D g2, double cx, double cy, boolean happyReunited) {
            g2.setColor(new Color(20, 50, 20, 95));
            g2.fillOval((int) (cx - 10), (int) (cy + 10), 20, 8);

            Graphics2D gg = (Graphics2D) g2.create();
            gg.translate(cx, cy);

            gg.setColor(new Color(255, 218, 185));
            gg.fillRect(-4, 6, 3, 7);
            gg.fillRect(1, 6, 3, 7);

            gg.setColor(new Color(240, 98, 146));
            Polygon dress = new Polygon(
                    new int[] { -5, 5, 9, -9 },
                    new int[] { -6, -6, 7, 7 },
                    4);
            gg.fillPolygon(dress);

            gg.setColor(new Color(255, 218, 185));
            if (!happyReunited) {
                double waveY = Math.sin(idleWaveTime) * 3.0;
                gg.fillOval(-10, (int) (-7 + waveY), 4, 6);
                gg.fillOval(6, -4, 4, 6);
            } else {
                gg.fillOval(-10, -4, 7, 4);
            }

            gg.setColor(new Color(78, 52, 46));
            gg.fillRoundRect(-9, -18, 18, 16, 8, 8);

            gg.setColor(new Color(255, 224, 195));
            gg.fillOval(-7, -19, 14, 14);

            gg.setColor(new Color(78, 52, 46));
            gg.fillArc(-8, -20, 16, 10, 0, 180);
            gg.setColor(new Color(255, 64, 129));
            gg.fillOval(3, -20, 5, 4);

            gg.setColor(Color.DARK_GRAY);
            gg.fillOval(-4, -13, 2, 3);
            gg.fillOval(1, -13, 2, 3);

            gg.dispose();
        }

        private void drawHintPath(Graphics2D g2) {
            List<Cell> path = state.route();
            if (path != null) {
                g2.setColor(new Color(255, 238, 88, 180));
                for (Cell cell : path) {
                    int px = cell.col() * TILE_SIZE + TILE_SIZE / 2 - 5;
                    int py = cell.row() * TILE_SIZE + TILE_SIZE / 2 - 5;
                    g2.fillOval(px, py, 10, 10);
                }
            }
        }
    }

    // =========================================================================
    // HELPER PARTIKEL VISUAL (DAUN & HATI)
    // =========================================================================
    private static class Particle {
        double x, y, vx, vy, life, maxLife;
        Color color;
        boolean isHeart;

        Particle(double x, double y, double vx, double vy, double life, Color color, boolean isHeart) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
            this.maxLife = life;
            this.color = color;
            this.isHeart = isHeart;
        }

        void update(double dt) {
            x += vx * dt;
            y += vy * dt;
            if (!isHeart) {
                vy += 120 * dt;
            }
            life -= dt;
        }

        void draw(Graphics2D g2) {
            int alpha = (int) Math.max(0, Math.min(255, (life / maxLife) * 255));
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
            if (isHeart) {
                int s = 6;
                g2.fillOval((int) x - s, (int) y - s / 2, s, s);
                g2.fillOval((int) x, (int) y - s / 2, s, s);
                g2.fillPolygon(
                        new int[] { (int) x - s, (int) x + s, (int) x },
                        new int[] { (int) y + 1, (int) y + 1, (int) y + s + 2 },
                        3);
            } else {
                g2.fillOval((int) x - 3, (int) y - 2, 7, 4);
            }
        }
    }
}