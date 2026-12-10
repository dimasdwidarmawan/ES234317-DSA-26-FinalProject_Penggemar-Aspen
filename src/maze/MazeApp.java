/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2025/2026
 * Group Capstone Project
 * Penggemar Aspen
 * 1 - 5026251058 - Dimas Dwi Darmawan
 * 2 - 5026251106 - Mohammad Daffa Balthazar Rusbini
 * 3 - 5026251221 - Fadhil Mauludi
 */
package maze;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MazeApp extends JFrame {

    /** Fixture "exit tak terjangkau" untuk uji manual: java -cp out maze.MazeApp unreachable */
    static final String[] UNREACHABLE_FIXTURE = { "S#E" };

    /** Peta kecil yang dipakai oleh test/maze/Checks.java (jangan dihapus). */
    static final Maze DEMO = new Maze("S..#...", ".#.#.#.", "...#.#.", ".#...#E", ".......");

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
    // "Ganti Taman" membuat peta acak yang dijamin punya jalan ke finish
    private final MazeGenerator mazeGenerator = new MazeGenerator();
    private static final int[] RANDOM_WIDTHS = { 15, 17 };
    private static final int RANDOM_HEIGHT = 13;
    private GameState gameState;
    private GardenMazePanel mazePanel;
    private JLabel statusLabel;
    private JLabel moveCounterLabel;
    private final SoundEffects sounds;

    public MazeApp() {
        this(null);
    }

    /** firstMap == null berarti peta taman pertama yang tetap (GARDEN_MAPS[0]). */
    public MazeApp(String[] firstMap) {
        sounds = new SoundEffects();
        initGameLogic(firstMap != null ? firstMap : GARDEN_MAPS[currentMapIndex]);

        setTitle("Garden Maze Escape - Reuniting in the Park");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                sounds.close();
            }
        });
        setLayout(new BorderLayout());

        // Header Panel bertema alam: baris 1 = judul + kontrol, baris 2 = pesan status.
        // Pesan status punya barisnya sendiri sehingga tidak pernah menumpuk dengan tombol.
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(46, 90, 54));

        JPanel headerRow = new JPanel(new BorderLayout(16, 0));
        headerRow.setOpaque(false);
        headerRow.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel titleLabel = new JLabel("Garden Maze Escape");
        titleLabel.setForeground(new Color(245, 250, 240));
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        headerRow.add(titleLabel, BorderLayout.WEST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightControls.setOpaque(false);

        moveCounterLabel = new JLabel("Langkah: 0");
        moveCounterLabel.setForeground(new Color(210, 240, 200));
        moveCounterLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        moveCounterLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));

        // Satu Action dipakai bersama oleh tombol dan tombol keyboard (Key Bindings),
        // sehingga klik tombol dan tekan tombol keyboard selalu melakukan hal yang sama.
        Action hintAction = new AbstractAction("Hint (H)") {
            @Override
            public void actionPerformed(ActionEvent e) {
                mazePanel.requestHint();
                mazePanel.requestFocusInWindow();
            }
        };
        Action restartAction = new AbstractAction("Ulangi (R)") {
            @Override
            public void actionPerformed(ActionEvent e) {
                restartGame();
            }
        };
        Action nextMapAction = new AbstractAction("Ganti Taman (N)") {
            @Override
            public void actionPerformed(ActionEvent e) {
                nextMap();
            }
        };

        JButton hintBtn = createStyledButton(hintAction);
        JButton resetBtn = createStyledButton(restartAction);
        JButton nextMapBtn = createStyledButton(nextMapAction);

        rightControls.add(moveCounterLabel);
        rightControls.add(hintBtn);
        rightControls.add(resetBtn);
        rightControls.add(nextMapBtn);
        headerRow.add(rightControls, BorderLayout.EAST);

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(new Color(34, 68, 41));
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(70, 120, 76)),
                BorderFactory.createEmptyBorder(7, 16, 7, 16)));
        statusLabel = new JLabel("Temui dia di ujung taman! WASD / Panah untuk jalan, H untuk hint, R untuk ulangi.");
        statusLabel.setForeground(new Color(225, 240, 218));
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        statusBar.add(statusLabel, BorderLayout.CENTER);

        topPanel.add(headerRow, BorderLayout.NORTH);
        topPanel.add(statusBar, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);

        // Panel Utama Game
        mazePanel = new GardenMazePanel(gameState);
        add(mazePanel, BorderLayout.CENTER);

        InputMap keys = mazePanel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actions = mazePanel.getActionMap();
        keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_H, 0), "hint");
        keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "restart");
        keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_N, 0), "nextMap");
        actions.put("hint", hintAction);
        actions.put("restart", restartAction);
        actions.put("nextMap", nextMapAction);

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        sounds.beginGame();
        mazePanel.requestFocusInWindow();
    }

    private void initGameLogic(String[] mapRows) {
        Maze maze = new Maze(mapRows);
        this.gameState = new GameState(maze, new BfsFinder());
    }

    private void nextMap() {
        int width = RANDOM_WIDTHS[(int) (Math.random() * RANDOM_WIDTHS.length)];
        initGameLogic(mazeGenerator.generate(width, RANDOM_HEIGHT));
        mazePanel.loadNewMaze(gameState);
        if ((getExtendedState() & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH) {
            // Layar penuh tetap layar penuh: cukup susun ulang panel
            mazePanel.revalidate();
        } else {
            // Jendela hanya membesar bila taman baru lebih lebar, tidak pernah mengecil
            Dimension before = getSize();
            pack();
            Dimension needed = getSize();
            setSize(Math.max(before.width, needed.width), Math.max(before.height, needed.height));
            if (!getSize().equals(before)) setLocationRelativeTo(null);
        }
        mazePanel.repaint();
        updateMoveLabel();
        statusLabel.setText("Taman baru dimuat! Temui dia di garis finish.");
        sounds.beginGame();
        mazePanel.requestFocusInWindow();
    }

    private void restartGame() {
        gameState.reset();
        mazePanel.resetVisualState(gameState);
        updateMoveLabel();
        statusLabel.setText("Mulai dari awal! Gunakan WASD / Panah untuk berjalan.");
        sounds.beginGame();
        mazePanel.requestFocusInWindow();
    }

    private void updateMoveLabel() {
        moveCounterLabel.setText("Langkah: " + gameState.moves());
    }

    private JButton createStyledButton(Action action) {
        JButton btn = new JButton(action);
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
        String[] firstMap = args.length > 0 && args[0].equals("unreachable") ? UNREACHABLE_FIXTURE : null;
        SwingUtilities.invokeLater(() -> new MazeApp(firstMap));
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

        // 2. Efek Mati saat menabrak semak + layar Game Over
        private static final double DEATH_DURATION = 1.8; // detik
        private boolean isDying = false;
        private double deathProgress = 0.0; // 0..1
        private boolean isGameOver = false;
        private boolean isWinOverlay = false;
        private double gameOverFade = 0.0; // 0..1
        private boolean resultMusicStarted = false;
        private int bumpDirRow = 0;
        private int bumpDirCol = 0;

        // Tombol pada kartu Game Over (koordinat panel) + sisa jarak BFS ke finish
        private final Rectangle playAgainBtn = new Rectangle();
        private final Rectangle changeMapBtn = new Rectangle();
        private boolean hoverPlayAgain = false;
        private boolean hoverChangeMap = false;
        private int remainingDistance = -1;

        // Cache gambar semak (dibuat ulang tiap ganti peta)
        private java.awt.image.BufferedImage bushLayer;
        private Maze bushLayerMaze;
        // Pemandangan kota di sekitar taman (mengisi ruang kosong saat layar penuh)
        private final CityBackdrop city = new CityBackdrop();
        private double bushLayerScale = 1.0;

        /**
         * Skala tampilan taman: 1.0 pada ukuran jendela awal, membesar saat layar penuh
         * sambil menyisakan ruang untuk jalan dan kota di sekelilingnya.
         */
        private double viewScale(int cols, int rows) {
            double byWidth = getWidth() * 0.62 / (cols * TILE_SIZE);
            double byHeight = getHeight() * 0.80 / (rows * TILE_SIZE);
            return Math.max(1.0, Math.min(2.2, Math.min(byWidth, byHeight)));
        }

        // 3. Efek Bersatu di Garis Finish
        private boolean isReunited = false;
        private double reunionProgress = 0.0;
        private double idleWaveTime = 0.0;

        // Penanda hint: hanya kotak berikutnya pada rute terpendek (state.route().get(1))
        private final HintTracker hint = new HintTracker();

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
                    if (isGameOver || isWinOverlay) {
                        int k = e.getKeyCode();
                        // R dan N ditangani Key Bindings (sama dengan tombol di header)
                        if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) {
                            restartGame();
                        }
                        return;
                    }
                    if (isReunited || isDying)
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
                    if ((isGameOver || isWinOverlay) && gameOverFade > 0.6) {
                        if (playAgainBtn.contains(e.getPoint())) {
                            restartGame();
                        } else if (changeMapBtn.contains(e.getPoint())) {
                            nextMap();
                        }
                    }
                }
            });
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    hoverPlayAgain = (isGameOver || isWinOverlay) && playAgainBtn.contains(e.getPoint());
                    hoverChangeMap = (isGameOver || isWinOverlay) && changeMapBtn.contains(e.getPoint());
                    setCursor(Cursor.getPredefinedCursor(hoverPlayAgain || hoverChangeMap
                            ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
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
            this.isDying = false;
            this.deathProgress = 0.0;
            this.isGameOver = false;
            this.isWinOverlay = false;
            this.gameOverFade = 0.0;
            this.resultMusicStarted = false;
            this.hoverPlayAgain = this.hoverChangeMap = false;
            this.playAgainBtn.setBounds(0, 0, 0, 0);
            this.changeMapBtn.setBounds(0, 0, 0, 0);
            setCursor(Cursor.getDefaultCursor());
            this.isReunited = false;
            this.reunionProgress = 0.0;
            this.hint.clear();
            this.particles.clear();
            syncPositionImmediate();
            repaint();
        }

        /** Tombol Hint: tandai kotak berikutnya dari posisi saat ini. Posisi & langkah tidak berubah. */
        public void requestHint() {
            if (isDying || isGameOver) return;
            hint.request(state);
            statusLabel.setText(hint.message());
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
            boolean hadHint = hint.status() != HintTracker.Status.HIDDEN;
            hint.afterMove(moved); // langkah yang berhasil menghapus penanda lama
            if (moved && hadHint) {
                statusLabel.setText("Langkah diambil. Tekan Hint lagi untuk langkah berikutnya.");
            }
            updateMoveLabel();

            if (moved) {
                sounds.playMove();
                // Berhasil melangkah -> Mulai animasi loncat!
                startRow = visualRow;
                startCol = visualCol;
                targetRow = state.player().row();
                targetCol = state.player().col();
                isHopping = true;
                hopProgress = 0.0;

                // Cek kemenangan via state.won()
                if (state.won()) {
                    sounds.win();
                    isReunited = true;
                    reunionProgress = 0.0;
                    statusLabel.setText("Yeay! Mereka bersatu di taman dalam " + state.moves() + " langkah!");
                    spawnReunionHearts(
                            targetCol * TILE_SIZE + TILE_SIZE / 2.0,
                            targetRow * TILE_SIZE + TILE_SIZE / 2.0);
                }
            } else if (!state.won()) {
                // move() mengembalikan false -> Menabrak semak-semak berduri -> MATI!
                sounds.lose();
                isHopping = false;
                visualRow = targetRow = startRow = prevRow;
                visualCol = targetCol = startCol = prevCol;
                isDying = true;
                deathProgress = 0.0;
                bumpDirRow = dRow;
                bumpDirCol = dCol;
                statusLabel.setText("Aduh! Tersangkut di semak berduri...");

                double px = (prevCol + dCol * 0.5) * TILE_SIZE + TILE_SIZE / 2.0;
                double py = (prevRow + dRow * 0.5) * TILE_SIZE + TILE_SIZE / 2.0;
                spawnLeafParticles(px, py, 22);
            }
        }

        private void updateAnimations(double dt) {
            idleWaveTime += dt * 4.0;
            city.update(dt);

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

            // Update Animasi Mati -> Game Over
            if (isDying) {
                deathProgress += dt / DEATH_DURATION;
                if (deathProgress >= 1.0) {
                    deathProgress = 1.0;
                    isDying = false;
                    isGameOver = true;
                    gameOverFade = 0.0;
                    List<Cell> rest = state.route();
                    remainingDistance = rest.isEmpty() ? -1 : rest.size() - 1;
                    statusLabel.setText("Game over \u2014 tekan ENTER untuk main lagi, atau N untuk ganti taman.");
                }
            }
            if (isReunited && reunionProgress >= 1.0 && !isWinOverlay) {
                isWinOverlay = true;
                gameOverFade = 0.0;
            }
            if ((isGameOver || isWinOverlay) && gameOverFade < 1.0) {
                gameOverFade = Math.min(1.0, gameOverFade + dt * 2.5);
            }
            if ((isGameOver || isWinOverlay) && gameOverFade >= 1.0 && !resultMusicStarted) {
                sounds.startResultLoop();
                resultMusicStarted = true;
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
            Graphics2D screen = (Graphics2D) g.create();
            screen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Maze maze = state.maze();
            int rows = maze.height();
            int cols = maze.width();

            // Taman ikut membesar saat jendela besar (layar penuh), tetapi tidak pernah mengecil
            double view = viewScale(cols, rows);
            int parkW = (int) Math.round(cols * TILE_SIZE * view);
            int parkH = (int) Math.round(rows * TILE_SIZE * view);
            int parkX = Math.max(0, (getWidth() - parkW) / 2);
            int parkY = Math.max(0, (getHeight() - parkH) / 2);
            // Latar belakang kota + taman diletakkan di tengah panel
            city.paint(screen, getWidth(), getHeight(), new Rectangle(parkX, parkY, parkW, parkH),
                    maze.start().row(), (int) Math.round(TILE_SIZE * view), view);
            Graphics2D g2 = (Graphics2D) screen.create();
            g2.translate(parkX, parkY);
            g2.scale(view, view);

            // Guncangan layar sesaat ketika menabrak semak
            if (isDying && deathProgress < 0.3) {
                double amp = 5.0 * (1.0 - deathProgress / 0.3);
                g2.translate((rand.nextDouble() - 0.5) * 2 * amp, (rand.nextDouble() - 0.5) * 2 * amp);
            }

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
            if (hint.status() == HintTracker.Status.NEXT_STEP && !isReunited && !isDying && !isGameOver) {
                drawHintMarker(g2);
            }

            // 3. Gambar Dekorasi Garis Finish (Garden Arch)
            Cell exitCell = maze.exit();
            int goalR = exitCell.row();
            int goalC = exitCell.col();
            drawGoalGardenArch(g2, goalC * TILE_SIZE, goalR * TILE_SIZE);

            // 4. Gambar Dinding (!maze.open(cell)) sebagai Semak-Semak (Bush) realistis
            if (bushLayer == null || bushLayerMaze != maze || bushLayerScale != view) {
                bushLayer = buildBushLayer(maze, view);
                bushLayerMaze = maze;
                bushLayerScale = view;
            }
            // gambar semak dibuat pada resolusi layar agar tetap tajam saat diperbesar
            Graphics2D bushG = (Graphics2D) g2.create();
            bushG.scale(1.0 / view, 1.0 / view);
            bushG.drawImage(bushLayer, 0, 0, null);
            bushG.dispose();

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

                if (isDying || isGameOver) {
                    drawDeathSequence(g2, boyBaseX, boyBaseY);
                } else {
                    double jumpHeight = isHopping ? Math.sin(hopProgress * Math.PI) * 12.0 : 0.0;
                    drawBoyCharacter(g2, boyBaseX, boyBaseY, jumpHeight, 0, false);
                }
            }

            // 6. Gambar Partikel (Daun terbang / Hati cinta)
            for (Particle p : particles) {
                p.draw(g2);
            }

            g2.dispose();

            // 7. Kilatan merah saat menabrak + layar Game Over (koordinat panel)
            if (isDying && deathProgress < 0.35) {
                int a = (int) (110 * (1.0 - deathProgress / 0.35));
                screen.setColor(new Color(200, 0, 0, a));
                screen.fillRect(0, 0, getWidth(), getHeight());
            }
            if (isGameOver || isWinOverlay) {
                drawResultOverlay(screen, isWinOverlay);
            }

            screen.dispose();
        }

        /**
         * Urutan animasi mati:
         * 0.00-0.20 tersentak masuk ke semak, 0.20-0.50 roboh ke tanah,
         * 0.50-1.00 tubuh memudar dan arwah melayang ke atas.
         */
        private void drawDeathSequence(Graphics2D g2, double cx, double cy) {
            double p = isGameOver ? 1.0 : deathProgress;
            int fallSide = bumpDirCol != 0 ? -bumpDirCol : -facingDir; // roboh menjauhi semak

            double offX = 0, offY = 0, angle = 0, bodyAlpha = 1.0;
            if (p < 0.2) {
                double impulse = Math.sin((p / 0.2) * Math.PI);
                offX = bumpDirCol * impulse * 14.0;
                offY = bumpDirRow * impulse * 14.0;
                angle = Math.sin((p / 0.2) * Math.PI * 6) * Math.toRadians(12); // gemetar
            } else {
                double t = Math.min(1.0, (p - 0.2) / 0.3);
                double ease = 1 - Math.pow(1 - t, 3);
                angle = fallSide * Math.toRadians(90) * ease;
                offY = 6.0 * ease;
                // sedikit memantul saat menyentuh tanah
                if (t >= 1.0 && p < 0.6) {
                    offY -= Math.sin(((p - 0.5) / 0.1) * Math.PI) * 3.0;
                }
                if (p > 0.5) {
                    bodyAlpha = 1.0 - 0.45 * Math.min(1.0, (p - 0.5) / 0.5);
                }
            }

            Graphics2D bg = (Graphics2D) g2.create();
            bg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) bodyAlpha));
            drawBoyCharacter(bg, cx + offX, cy + offY, 0, angle, false);
            bg.dispose();

            // Bintang-bintang pusing di atas tubuh
            if (p > 0.35) {
                double sa = isGameOver ? 0.8 : Math.min(1.0, (p - 0.35) / 0.15);
                for (int i = 0; i < 3; i++) {
                    double a = idleWaveTime * 1.3 + i * (Math.PI * 2 / 3);
                    double sx = cx + offX + Math.cos(a) * 11;
                    double sy = cy + offY - 8 + Math.sin(a) * 4;
                    drawStar(g2, sx, sy, 3.5, new Color(255, 214, 0, (int) (230 * sa)));
                }
            }

            // Arwah melayang ke atas
            if (!isGameOver && p > 0.5) {
                double t = (p - 0.5) / 0.5;
                double ghostAlpha = t < 0.3 ? t / 0.3 : 1.0 - (t - 0.3) / 0.7;
                double gx = cx + Math.sin(t * Math.PI * 3) * 4;
                double gy = cy - 6 - t * 38;
                drawGhost(g2, gx, gy, Math.max(0, Math.min(1, ghostAlpha)));
            }
        }

        private void drawStar(Graphics2D g2, double cx, double cy, double r, Color color) {
            int[] xs = new int[10];
            int[] ys = new int[10];
            for (int i = 0; i < 10; i++) {
                double rad = (i % 2 == 0) ? r : r * 0.45;
                double a = -Math.PI / 2 + i * Math.PI / 5;
                xs[i] = (int) Math.round(cx + Math.cos(a) * rad);
                ys[i] = (int) Math.round(cy + Math.sin(a) * rad);
            }
            g2.setColor(color);
            g2.fillPolygon(xs, ys, 10);
        }

        private void drawGhost(Graphics2D g2, double cx, double cy, double alpha) {
            Graphics2D gg = (Graphics2D) g2.create();
            gg.translate(cx, cy);
            gg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));

            java.awt.geom.Path2D body = new java.awt.geom.Path2D.Double();
            body.moveTo(-8, 2);
            body.curveTo(-8, -14, 8, -14, 8, 2);
            body.lineTo(8, 9);
            double wave = idleWaveTime * 2;
            for (int i = 0; i < 4; i++) {
                double x0 = 8 - i * 4;
                double dip = (i % 2 == 0 ? 3 : 0) + Math.sin(wave + i) * 1.0;
                body.quadTo(x0 - 2, 9 + dip, x0 - 4, 9);
            }
            body.closePath();

            gg.setColor(new Color(255, 255, 255, 60));
            gg.fill(new java.awt.geom.Ellipse2D.Double(-12, -14, 24, 28));
            gg.setColor(new Color(245, 248, 255, 230));
            gg.fill(body);
            gg.setColor(new Color(170, 180, 210, 200));
            gg.setStroke(new BasicStroke(1f));
            gg.draw(body);

            gg.setColor(new Color(60, 60, 80));
            gg.fillOval(-4, -5, 3, 4);
            gg.fillOval(1, -5, 3, 4);
            gg.drawArc(-2, -1, 4, 3, 0, 180); // mulut sedih
            gg.dispose();
        }

        private void drawResultOverlay(Graphics2D g2, boolean won) {
            double f = gameOverFade;
            double ease = 1 - Math.pow(1 - f, 3);
            int w = getWidth();
            int h = getHeight();

            Graphics2D o = (Graphics2D) g2.create();
            o.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            o.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            // Latar gelap dengan vignette
            float radius = (float) Math.max(w, h) * 0.75f;
            o.setPaint(new RadialGradientPaint(new java.awt.geom.Point2D.Float(w / 2f, h / 2f), radius,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(8, 14, 10, (int) (150 * f)), new Color(4, 8, 5, (int) (215 * f)) }));
            o.fillRect(0, 0, w, h);

            o.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) f));

            // Kartu
            int cardW = Math.min(380, w - 48);
            int cardH = 292;
            int cardX = (w - cardW) / 2;
            int cardY = (int) ((h - cardH) / 2 + 12 + (1 - ease) * 36);

            for (int i = 0; i < 8; i++) { // bayangan lembut
                o.setColor(new Color(0, 0, 0, 14));
                o.fillRoundRect(cardX - i, cardY - i + 8, cardW + 2 * i, cardH + 2 * i, 22 + i, 22 + i);
            }
            o.setColor(new Color(252, 252, 250));
            o.fillRoundRect(cardX, cardY, cardW, cardH, 20, 20);

            // Ikon hasil menonjol di atas kartu
            int iconR = 30;
            int icx = w / 2;
            int icy = cardY;
            o.setColor(new Color(252, 252, 250));
            o.fillOval(icx - iconR - 6, icy - iconR - 6, (iconR + 6) * 2, (iconR + 6) * 2);
            o.setPaint(won
                    ? new GradientPaint(icx, icy - iconR, new Color(102, 187, 106), icx, icy + iconR,
                            new Color(46, 125, 50))
                    : new GradientPaint(icx, icy - iconR, new Color(239, 83, 80), icx, icy + iconR,
                            new Color(198, 40, 40)));
            o.fillOval(icx - iconR, icy - iconR, iconR * 2, iconR * 2);
            o.setColor(Color.WHITE);
            if (won) {
                o.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                o.drawLine(icx - 12, icy, icx - 3, icy + 9);
                o.drawLine(icx - 3, icy + 9, icx + 14, icy - 10);
            } else {
                o.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int xs = 10;
                o.drawLine(icx - xs, icy - xs, icx + xs, icy + xs);
                o.drawLine(icx + xs, icy - xs, icx - xs, icy + xs);
            }

            // Judul + subjudul
            int y = cardY + iconR + 38;
            o.setFont(new Font("SansSerif", Font.BOLD, 26));
            drawCentered(o, won ? "YOU WIN!" : "Game Over", w / 2, y, new Color(33, 37, 41));
            y += 24;
            o.setFont(new Font("SansSerif", Font.PLAIN, 13));
            drawCentered(o, won ? "Kamu berhasil menemukan jalan keluar!"
                    : "Kamu tersangkut di semak berduri.", w / 2, y, new Color(108, 117, 125));

            // Statistik
            y += 18;
            int pad = 24;
            int gap = 12;
            int boxW = (cardW - pad * 2 - gap) / 2;
            int boxH = 58;
            String rest = remainingDistance >= 0 ? String.valueOf(remainingDistance) : "-";
            drawStatBox(o, cardX + pad, y, boxW, boxH, "LANGKAH", String.valueOf(state.moves()));
            drawStatBox(o, cardX + pad + boxW + gap, y, boxW, boxH,
                    won ? "HASIL" : "SISA KE FINISH", won ? "MENANG" : rest);

            // Tombol
            y += boxH + 18;
            int btnH = 40;
            playAgainBtn.setBounds(cardX + pad, y, boxW, btnH);
            changeMapBtn.setBounds(cardX + pad + boxW + gap, y, boxW, btnH);

            o.setColor(hoverPlayAgain ? new Color(56, 142, 60) : new Color(46, 125, 50));
            o.fillRoundRect(playAgainBtn.x, playAgainBtn.y, playAgainBtn.width, playAgainBtn.height, 10, 10);
            o.setFont(new Font("SansSerif", Font.BOLD, 14));
            drawCentered(o, "Main Lagi", (int) playAgainBtn.getCenterX(), playAgainBtn.y + 25, Color.WHITE);

            o.setColor(hoverChangeMap ? new Color(237, 245, 236) : new Color(252, 252, 250));
            o.fillRoundRect(changeMapBtn.x, changeMapBtn.y, changeMapBtn.width, changeMapBtn.height, 10, 10);
            o.setColor(new Color(46, 125, 50));
            o.setStroke(new BasicStroke(1.5f));
            o.drawRoundRect(changeMapBtn.x, changeMapBtn.y, changeMapBtn.width - 1, changeMapBtn.height - 1, 10, 10);
            drawCentered(o, "Ganti Taman", (int) changeMapBtn.getCenterX(), changeMapBtn.y + 25,
                    new Color(46, 125, 50));

            // Petunjuk keyboard
            y += btnH + 20;
            o.setFont(new Font("SansSerif", Font.PLAIN, 11));
            drawCentered(o, "ENTER  main lagi     \u00b7     N  ganti taman", w / 2, y, new Color(134, 142, 150));

            o.dispose();
        }

        private void drawStatBox(Graphics2D o, int x, int y, int w, int h, String label, String value) {
            o.setColor(new Color(241, 245, 240));
            o.fillRoundRect(x, y, w, h, 12, 12);
            o.setFont(new Font("SansSerif", Font.BOLD, 10));
            drawCentered(o, label, x + w / 2, y + 19, new Color(120, 134, 122));
            o.setFont(new Font("SansSerif", Font.BOLD, 22));
            drawCentered(o, value, x + w / 2, y + 45, new Color(33, 37, 41));
        }

        private void drawCentered(Graphics2D o, String text, int cx, int baselineY, Color color) {
            FontMetrics fm = o.getFontMetrics();
            o.setColor(color);
            o.drawString(text, cx - fm.stringWidth(text) / 2, baselineY);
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

        /**
         * Membuat satu gambar berisi seluruh semak pada peta. Gambar ini di-cache
         * sehingga daun-daun tidak perlu digambar ulang setiap frame.
         */
        private java.awt.image.BufferedImage buildBushLayer(Maze maze, double scale) {
            int rows = maze.height();
            int cols = maze.width();
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
                    (int) Math.ceil(cols * TILE_SIZE * scale), (int) Math.ceil(rows * TILE_SIZE * scale),
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.scale(scale, scale);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            // Pass 1: bayangan lembut di tanah (jatuh ke bawah-kanan)
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (maze.open(new Cell(r, c))) continue;
                    int x = c * TILE_SIZE, y = r * TILE_SIZE;
                    for (int i = 0; i < 4; i++) {
                        g.setColor(new Color(20, 45, 15, 22));
                        g.fillRoundRect(x - 1 + i, y + 3 + i, TILE_SIZE + 2 - i, TILE_SIZE + 1 - i, 18, 18);
                    }
                }
            }

            // Pass 2: massa dasar semak yang gelap, menyambung ke semak tetangga
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (maze.open(new Cell(r, c))) continue;
                    drawBushBase(g, maze, r, c);
                }
            }

            // Pass 3: rumpun dedaunan berlapis (gelap -> terang)
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (maze.open(new Cell(r, c))) continue;
                    drawBushFoliage(g, maze, r, c);
                }
            }

            g.dispose();
            return img;
        }

        private boolean isWall(Maze maze, int r, int c) {
            if (r < 0 || c < 0 || r >= maze.height() || c >= maze.width()) return true;
            return !maze.open(new Cell(r, c));
        }

        private void drawBushBase(Graphics2D g, Maze maze, int r, int c) {
            int x = c * TILE_SIZE, y = r * TILE_SIZE;
            boolean up = isWall(maze, r - 1, c), down = isWall(maze, r + 1, c);
            boolean left = isWall(maze, r, c - 1), right = isWall(maze, r, c + 1);
            int inset = 3;

            int x0 = x + (left ? 0 : inset);
            int y0 = y + (up ? 0 : inset);
            int x1 = x + TILE_SIZE - (right ? 0 : inset);
            int y1 = y + TILE_SIZE - (down ? 0 : inset);

            Paint grad = new GradientPaint(x, y, new Color(36, 92, 38), x, y + TILE_SIZE, new Color(16, 52, 22));
            g.setPaint(grad);
            g.fillRoundRect(x0, y0, x1 - x0, y1 - y0, 22, 22);
            // isi sudut yang tersambung agar pagar semak terlihat menyatu
            if (left) g.fillRect(x, y0, TILE_SIZE / 2, y1 - y0);
            if (right) g.fillRect(x + TILE_SIZE / 2, y0, TILE_SIZE / 2, y1 - y0);
            if (up) g.fillRect(x0, y, x1 - x0, TILE_SIZE / 2);
            if (down) g.fillRect(x0, y + TILE_SIZE / 2, x1 - x0, TILE_SIZE / 2);
        }

        private void drawBushFoliage(Graphics2D g, Maze maze, int r, int c) {
            int x = c * TILE_SIZE, y = r * TILE_SIZE;
            Random rnd = new Random(r * 7919L + c * 104729L + 17);
            boolean up = isWall(maze, r - 1, c), down = isWall(maze, r + 1, c);
            boolean left = isWall(maze, r, c - 1), right = isWall(maze, r, c + 1);

            // batas area daun: sedikit tumpah ke jalan setapak agar tepinya organik
            double minX = x + (left ? -2 : 1), maxX = x + TILE_SIZE + (right ? 2 : -1);
            double minY = y + (up ? -2 : 0), maxY = y + TILE_SIZE + (down ? 2 : -3);

            Color[] palette = {
                    new Color(18, 58, 24), new Color(27, 79, 33), new Color(38, 101, 42),
                    new Color(52, 125, 52), new Color(74, 150, 64), new Color(104, 176, 80),
                    new Color(140, 200, 104)
            };

            // 3-4 pusat rumpun per petak
            int clumps = 3 + rnd.nextInt(2);
            double[][] centers = new double[clumps][2];
            for (int i = 0; i < clumps; i++) {
                centers[i][0] = x + 8 + rnd.nextDouble() * (TILE_SIZE - 16);
                centers[i][1] = y + 8 + rnd.nextDouble() * (TILE_SIZE - 16);
            }

            // lapisan: daun gelap di dalam, daun terang di sisi atas-kiri (arah cahaya)
            int[][] layers = { { 0, 2, 34 }, { 1, 4, 30 }, { 3, 5, 22 }, { 5, 6, 10 } };
            for (int li = 0; li < layers.length; li++) {
                int lo = layers[li][0], hi = layers[li][1], count = layers[li][2];
                double spread = 11 - li * 2.2;
                double lightBias = li * 2.6; // geser ke kiri-atas untuk lapisan terang
                for (int i = 0; i < count; i++) {
                    double[] ctr = centers[rnd.nextInt(clumps)];
                    double lx = ctr[0] + rnd.nextGaussian() * spread - lightBias;
                    double ly = ctr[1] + rnd.nextGaussian() * spread - lightBias;
                    lx = Math.max(minX, Math.min(maxX, lx));
                    ly = Math.max(minY, Math.min(maxY, ly));
                    Color base = palette[lo + rnd.nextInt(hi - lo + 1)];
                    drawLeaf(g, lx, ly, 5 + rnd.nextDouble() * 4, 3 + rnd.nextDouble() * 2,
                            rnd.nextDouble() * Math.PI, base);
                }
            }

            // celah gelap kecil untuk kedalaman
            g.setColor(new Color(8, 30, 12, 120));
            for (int i = 0; i < 5; i++) {
                double gx = x + 6 + rnd.nextDouble() * (TILE_SIZE - 12);
                double gy = y + 10 + rnd.nextDouble() * (TILE_SIZE - 16);
                g.fill(new java.awt.geom.Ellipse2D.Double(gx, gy, 2.5, 2));
            }

            // kilau embun / pantulan cahaya
            g.setColor(new Color(220, 255, 200, 120));
            for (int i = 0; i < 4; i++) {
                double sx = x + 4 + rnd.nextDouble() * (TILE_SIZE - 14);
                double sy = y + 3 + rnd.nextDouble() * (TILE_SIZE / 2.0);
                g.fill(new java.awt.geom.Ellipse2D.Double(sx, sy, 1.6, 1.6));
            }

            // sesekali bunga kecil atau buah beri
            int deco = rnd.nextInt(6);
            if (deco == 0) {
                for (int i = 0; i < 3; i++) {
                    drawTinyFlower(g, x + 7 + rnd.nextDouble() * (TILE_SIZE - 14),
                            y + 7 + rnd.nextDouble() * (TILE_SIZE - 16),
                            rnd.nextBoolean() ? new Color(255, 255, 255) : new Color(248, 160, 190));
                }
            } else if (deco == 1) {
                for (int i = 0; i < 4; i++) {
                    double bx = x + 8 + rnd.nextDouble() * (TILE_SIZE - 16);
                    double by = y + 10 + rnd.nextDouble() * (TILE_SIZE - 18);
                    g.setColor(new Color(150, 20, 35));
                    g.fill(new java.awt.geom.Ellipse2D.Double(bx, by, 4, 4));
                    g.setColor(new Color(255, 160, 160, 200));
                    g.fill(new java.awt.geom.Ellipse2D.Double(bx + 0.8, by + 0.6, 1.3, 1.3));
                }
            }
        }

        private void drawLeaf(Graphics2D g, double cx, double cy, double w, double h, double angle, Color color) {
            java.awt.geom.AffineTransform old = g.getTransform();
            g.translate(cx, cy);
            g.rotate(angle);
            java.awt.geom.Path2D leaf = new java.awt.geom.Path2D.Double();
            leaf.moveTo(-w / 2, 0);
            leaf.quadTo(0, -h, w / 2, 0);
            leaf.quadTo(0, h, -w / 2, 0);
            leaf.closePath();
            g.setColor(color);
            g.fill(leaf);
            // tulang daun tipis
            g.setColor(new Color(Math.min(255, color.getRed() + 25), Math.min(255, color.getGreen() + 30),
                    Math.min(255, color.getBlue() + 20), 110));
            g.setStroke(new BasicStroke(0.5f));
            g.draw(new java.awt.geom.Line2D.Double(-w / 2 + 1, 0, w / 2 - 1, 0));
            g.setTransform(old);
        }

        private void drawTinyFlower(Graphics2D g, double cx, double cy, Color petal) {
            g.setColor(petal);
            for (int i = 0; i < 5; i++) {
                double a = i * Math.PI * 2 / 5;
                g.fill(new java.awt.geom.Ellipse2D.Double(cx + Math.cos(a) * 2 - 1.5, cy + Math.sin(a) * 2 - 1.5, 3, 3));
            }
            g.setColor(new Color(255, 205, 60));
            g.fill(new java.awt.geom.Ellipse2D.Double(cx - 1.2, cy - 1.2, 2.4, 2.4));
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
            if ((isDying && deathProgress > 0.2) || isGameOver) {
                // Mata "X" saat pingsan / mati
                pg.setStroke(new BasicStroke(1.3f));
                for (int ex : new int[] { -4 + eyeOffset, 2 + eyeOffset }) {
                    pg.drawLine(ex - 1, -14, ex + 2, -11);
                    pg.drawLine(ex + 2, -14, ex - 1, -11);
                }
            } else {
                pg.fillOval(-4 + eyeOffset, -13, 2, 3);
                pg.fillOval(2 + eyeOffset, -13, 2, 3);
            }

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

        /** Sorot kotak berikutnya dan beri panah ke arah langkah yang disarankan. */
        private void drawHintMarker(Graphics2D g2) {
            Cell next = hint.target();
            int x = next.col() * TILE_SIZE;
            int y = next.row() * TILE_SIZE;
            float pulse = (float) (0.6 + 0.4 * Math.abs(Math.sin(idleWaveTime * 0.8)));

            g2.setColor(new Color(255, 235, 59, 120));
            g2.fillRoundRect(x + 3, y + 3, TILE_SIZE - 6, TILE_SIZE - 6, 12, 12);
            Stroke old = g2.getStroke();
            g2.setStroke(new BasicStroke(2.5f));
            g2.setColor(new Color(255, 179, 0, (int) (255 * pulse)));
            g2.drawRoundRect(x + 3, y + 3, TILE_SIZE - 6, TILE_SIZE - 6, 12, 12);

            // panah (chevron) ke arah langkah berikutnya
            Graphics2D ag = (Graphics2D) g2.create();
            ag.translate(x + TILE_SIZE / 2.0, y + TILE_SIZE / 2.0);
            switch (hint.direction()) {
                case "bawah": ag.rotate(Math.PI / 2); break;
                case "kiri": ag.rotate(Math.PI); break;
                case "atas": ag.rotate(-Math.PI / 2); break;
                default: break; // kanan
            }
            ag.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            ag.setColor(new Color(230, 81, 0));
            ag.drawPolyline(new int[] { -5, 4, -5 }, new int[] { -8, 0, 8 }, 3);
            ag.dispose();
            g2.setStroke(old);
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