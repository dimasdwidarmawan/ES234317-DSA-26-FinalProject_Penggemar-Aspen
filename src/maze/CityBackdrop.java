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

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pemandangan kota di sekeliling taman, mengisi ruang kosong saat jendela lebih besar dari labirin.
 *
 * Susunan dari taman ke luar: rumput tepi + pagar kayu dengan gerbang (sejajar baris start),
 * trotoar, jalan raya dua lajur (lalu lintas lajur kiri seperti di Indonesia), trotoar luar
 * dengan pohon, lalu blok kota berisi gedung, taman kecil, parkiran dan jalan kecil.
 *
 * Bagian yang diam digambar sekali ke cache; mobil, motor, bus, pejalan kaki, lampu antena
 * dan bayangan awan digambar ulang setiap frame. Murni lapisan tampilan: tidak menyentuh
 * GameState, Maze, maupun animasi pemain.
 */
final class CityBackdrop {
    // Jarak dari tepi labirin (piksel)
    private static final int FENCE = 9;
    private static final int PARK_EDGE = 18;
    private static final int ROAD_IN = 38;
    private static final int ROAD_OUT = 128;
    private static final int BAND_OUT = 148;
    private static final int LOCAL_STREET = 36;
    private static final int LANE = (ROAD_OUT - ROAD_IN) / 4; // jarak pusat lajur dari kerb
    private static final int WALK = ROAD_IN - PARK_EDGE;       // lebar trotoar (sama di sisi dalam & luar)
    private static final int LOCAL_LANE = 6;                   // jarak lajur jalan kecil dari garis tengah

    private static final Color GROUND = new Color(184, 180, 170);
    private static final Color SIDEWALK = new Color(212, 207, 197);
    private static final Color CURB = new Color(150, 146, 138);
    private static final Color ASPHALT = new Color(60, 64, 69);
    private static final Color LOCAL_ASPHALT = new Color(78, 82, 87);
    private static final Color VERGE = new Color(132, 184, 100);
    private static final Color[] ROOFS = {
            new Color(176, 92, 74), new Color(196, 120, 88), new Color(150, 156, 164),
            new Color(122, 130, 140), new Color(214, 196, 160), new Color(98, 110, 128),
            new Color(170, 176, 150), new Color(204, 164, 120), new Color(140, 120, 110)
    };
    private static final Color[] CAR_COLORS = {
            new Color(229, 57, 53), new Color(30, 136, 229), new Color(250, 250, 250),
            new Color(33, 33, 33), new Color(158, 158, 158), new Color(255, 193, 7),
            new Color(67, 160, 71), new Color(142, 36, 170), new Color(255, 112, 67)
    };
    private static final Color[] SHIRTS = {
            new Color(239, 83, 80), new Color(66, 165, 245), new Color(255, 238, 88),
            new Color(102, 187, 106), new Color(171, 71, 188), new Color(255, 167, 38),
            new Color(236, 239, 241), new Color(38, 50, 56)
    };

    private BufferedImage layer;
    private String layerKey = "";
    private final List<Car> cars = new ArrayList<>();
    private final List<Walker> walkers = new ArrayList<>();
    private final List<Point> antennas = new ArrayList<>();
    private final List<Cloud> clouds = new ArrayList<>();
    /** Sambungan jalan kecil ke jalan raya (memotong trotoar); pohon & lampu tidak boleh di sini. */
    private final List<Rectangle> junctions = new ArrayList<>();
    private double time;
    private int width;
    private int height;

    /** Dipanggil dari loop animasi panel. */
    void update(double dt) {
        time += dt;
        moveCarsWithoutCrashing(dt);
        for (Walker p : walkers) p.update(dt);
        for (Cloud c : clouds) c.update(dt, width);
    }

    /**
     * Setiap kendaraan berhenti bila ada kendaraan lain tepat di depannya (antre di belakangnya
     * atau menunggu di persimpangan). Bila dua kendaraan saling menghalangi, yang urutannya
     * lebih awal jalan duluan supaya tidak macet selamanya.
     */
    private void moveCarsWithoutCrashing(double dt) {
        int n = cars.size();
        double[][] pose = new double[n][];
        for (int i = 0; i < n; i++) pose[i] = cars.get(i).pose();
        boolean[][] blocks = new boolean[n][];
        for (int i = 0; i < n; i++) {
            blocks[i] = new boolean[n];
            double hx = Math.sin(pose[i][2]), hy = -Math.cos(pose[i][2]);
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                // periksa depan, tengah, dan belakang badan kendaraan lain
                double ox = Math.sin(pose[j][2]), oy = -Math.cos(pose[j][2]);
                double oh = cars.get(j).halfLength();
                for (int k = -1; k <= 1 && !blocks[i][j]; k++) {
                    double dx = pose[j][0] + ox * oh * k - pose[i][0];
                    double dy = pose[j][1] + oy * oh * k - pose[i][1];
                    double ahead = dx * hx + dy * hy;
                    double side = Math.abs(dx * -hy + dy * hx);
                    if (ahead > 0 && ahead < cars.get(i).halfLength() + 16 && side < 13) blocks[i][j] = true;
                }
            }
        }
        for (int i = 0; i < n; i++) {
            boolean stop = false;
            for (int j = 0; j < n && !stop; j++) {
                if (blocks[i][j] && !(blocks[j][i] && i < j)) stop = true;
            }
            Car c = cars.get(i);
            // pengaman: jangan menunggu selamanya bila tiga kendaraan saling mengunci
            if (stop && c.waited < 3.0) {
                c.waited += dt;
            } else {
                c.waited = 0;
                c.update(dt);
            }
        }
    }

    /**
     * Gambar kota memenuhi panel. park = posisi labirin di panel; gateRow = baris start
     * (gerbang pagar diletakkan sejajar baris ini di sisi kiri).
     */
    void paint(Graphics2D g, int w, int h, Rectangle park, int gateRow, int tile, double scale) {
        String key = w + "x" + h + "@" + park.x + "," + park.y + "," + park.width + "," + park.height
                + "#" + gateRow + "*" + scale;
        if (layer == null || !key.equals(layerKey)) {
            build(Math.max(1, w), Math.max(1, h), park, gateRow, tile, scale);
            layerKey = key;
        }
        g.drawImage(layer, 0, 0, null);

        // objek bergerak digambar di koordinat logis (sebelum diperbesar)
        Graphics2D d = (Graphics2D) g.create();
        d.scale(scale, scale);
        d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (Walker p : walkers) p.draw(d, time);
        for (Car c : cars) c.draw(d);
        for (int i = 0; i < antennas.size(); i++) {
            Point a = antennas.get(i);
            double blink = Math.sin(time * 3.0 + i * 1.7);
            if (blink > 0.2) {
                d.setColor(new Color(255, 60, 60, 90));
                d.fill(new Ellipse2D.Double(a.x - 4, a.y - 4, 8, 8));
                d.setColor(new Color(255, 40, 40));
                d.fill(new Ellipse2D.Double(a.x - 1.5, a.y - 1.5, 3, 3));
            }
        }
        for (Cloud c : clouds) c.draw(d);
        d.dispose();
    }

    // ---------------------------------------------------------------------------------------
    // Lapisan statis
    // ---------------------------------------------------------------------------------------

    private void build(int pixelW, int pixelH, Rectangle parkPx, int gateRow, int tilePx, double scale) {
        // Semua ukuran di bawah dalam koordinat logis; gambar cache tetap beresolusi penuh.
        int w = (int) Math.ceil(pixelW / scale);
        int h = (int) Math.ceil(pixelH / scale);
        Rectangle park = new Rectangle((int) Math.round(parkPx.x / scale), (int) Math.round(parkPx.y / scale),
                (int) Math.round(parkPx.width / scale), (int) Math.round(parkPx.height / scale));
        int tile = (int) Math.round(tilePx / scale);
        width = w;
        height = h;
        layer = new BufferedImage(pixelW, pixelH, BufferedImage.TYPE_INT_RGB);
        cars.clear();
        walkers.clear();
        antennas.clear();
        clouds.clear();
        junctions.clear();

        Graphics2D g = layer.createGraphics();
        g.scale(scale, scale);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Random rnd = new Random(20261210L + w * 31L + h * 17L + park.width * 7L);

        int left = park.x, top = park.y;
        int right = park.x + park.width, bottom = park.y + park.height;
        int gateY = top + gateRow * tile + tile / 2;

        g.setColor(GROUND);
        g.fillRect(0, 0, w, h);

        // 1. Blok kota di 8 wilayah di luar jalan lingkar
        int[] xs = { 0, left - BAND_OUT, left - PARK_EDGE, right + PARK_EDGE, right + BAND_OUT, w };
        int[] ys = { 0, top - BAND_OUT, top - PARK_EDGE, bottom + PARK_EDGE, bottom + BAND_OUT, h };
        int[][] spans = { { 0, 1 }, { 2, 3 }, { 4, 5 } };
        Rectangle screen = new Rectangle(0, 0, w, h);
        for (int[] sx : spans) {
            for (int[] sy : spans) {
                if (sx[0] == 2 && sy[0] == 2) continue; // tengah = taman
                Rectangle r = new Rectangle(xs[sx[0]], ys[sy[0]], xs[sx[1]] - xs[sx[0]], ys[sy[1]] - ys[sy[0]]);
                if (r.width <= 0 || r.height <= 0) continue;
                r = r.intersection(screen);
                if (r.width >= 24 && r.height >= 24) fillDistrict(g, r, rnd);
            }
        }

        // 2. Trotoar dan jalan raya lingkar (jalan memanjang sampai tepi layar)
        drawMainRoads(g, w, h, left, top, right, bottom, rnd);
        drawJunctions(g);

        // 3. Taman: rumput tepi, pagar, gerbang
        drawParkEdge(g, left, top, right, bottom, gateY, rnd);

        // 4. Pohon di trotoar luar, lampu jalan di trotoar dalam
        drawStreetTrees(g, w, h, left, top, right, bottom, rnd);
        drawStreetLamps(g, w, h, left, top, right, bottom, gateY);

        // 5. Pejalan kaki dan awan
        addWalkers(w, h, left, top, right, bottom, rnd);
        for (int i = 0; i < 3; i++) {
            clouds.add(new Cloud(rnd.nextDouble() * w, rnd.nextDouble() * h,
                    180 + rnd.nextDouble() * 180, 100 + rnd.nextDouble() * 90, 8 + rnd.nextDouble() * 8));
        }
        g.dispose();
    }

    private void drawMainRoads(Graphics2D g, int w, int h, int left, int top, int right, int bottom, Random rnd) {
        int roadW = ROAD_OUT - ROAD_IN;

        // trotoar (pita lebar), lalu aspal di atasnya
        g.setColor(SIDEWALK);
        g.fillRect(left - BAND_OUT, 0, BAND_OUT - PARK_EDGE, h);
        g.fillRect(right + PARK_EDGE, 0, BAND_OUT - PARK_EDGE, h);
        g.fillRect(0, top - BAND_OUT, w, BAND_OUT - PARK_EDGE);
        g.fillRect(0, bottom + PARK_EDGE, w, BAND_OUT - PARK_EDGE);
        drawPavingSeams(g, w, h, left, top, right, bottom);

        g.setColor(ASPHALT);
        g.fillRect(left - ROAD_OUT, 0, roadW, h);
        g.fillRect(right + ROAD_IN, 0, roadW, h);
        g.fillRect(0, top - ROAD_OUT, w, roadW);
        g.fillRect(0, bottom + ROAD_IN, w, roadW);

        // kerb
        g.setColor(CURB);
        g.setStroke(new BasicStroke(2f));
        for (int x : new int[] { left - ROAD_OUT, left - ROAD_IN, right + ROAD_IN, right + ROAD_OUT }) {
            g.drawLine(x, 0, x, h);
        }
        for (int y : new int[] { top - ROAD_OUT, top - ROAD_IN, bottom + ROAD_IN, bottom + ROAD_OUT }) {
            g.drawLine(0, y, w, y);
        }
        // perempatan ditutup aspal lagi agar kerb tidak memotongnya
        g.setColor(ASPHALT);
        for (int x : new int[] { left - ROAD_OUT, right + ROAD_IN }) {
            for (int y : new int[] { top - ROAD_OUT, bottom + ROAD_IN }) {
                g.fillRect(x, y, roadW, roadW);
            }
        }

        // marka putus-putus di tengah jalan
        g.setColor(new Color(245, 245, 235));
        g.setStroke(new BasicStroke(2f));
        int[][] hGaps = { { top - ROAD_OUT, top - ROAD_IN }, { bottom + ROAD_IN, bottom + ROAD_OUT } };
        int[][] vGaps = { { left - ROAD_OUT, left - ROAD_IN }, { right + ROAD_IN, right + ROAD_OUT } };
        for (int cx : new int[] { left - (ROAD_OUT + ROAD_IN) / 2, right + (ROAD_OUT + ROAD_IN) / 2 }) {
            for (int y = 0; y < h; y += 34) {
                if (!inside(y, hGaps) && !inside(y + 18, hGaps)) g.drawLine(cx, y, cx, y + 18);
            }
        }
        for (int cy : new int[] { top - (ROAD_OUT + ROAD_IN) / 2, bottom + (ROAD_OUT + ROAD_IN) / 2 }) {
            for (int x = 0; x < w; x += 34) {
                if (!inside(x, vGaps) && !inside(x + 18, vGaps)) g.drawLine(x, cy, x + 18, cy);
            }
        }

        // zebra cross di setiap sisi perempatan
        for (int x : new int[] { left - ROAD_OUT, right + ROAD_IN }) {
            zebraAcrossVertical(g, x, top - ROAD_IN + 4);
            zebraAcrossVertical(g, x, bottom + ROAD_IN - 22);
        }
        for (int y : new int[] { top - ROAD_OUT, bottom + ROAD_IN }) {
            zebraAcrossHorizontal(g, left - ROAD_IN + 4, y);
            zebraAcrossHorizontal(g, right + ROAD_IN - 22, y);
        }

        // lajur kendaraan (lajur kiri: turun di sisi kanan layar, naik di sisi kiri)
        if (left - ROAD_IN > 0) {
            addLane(true, left - ROAD_OUT + LANE, -1, h, rnd, true);
            addLane(true, left - ROAD_IN - LANE, 1, h, rnd, true);
        }
        if (right + ROAD_IN < w) {
            addLane(true, right + ROAD_IN + LANE, -1, h, rnd, true);
            addLane(true, right + ROAD_OUT - LANE, 1, h, rnd, true);
        }
        if (top - ROAD_IN > 0) {
            addLane(false, top - ROAD_OUT + LANE, 1, w, rnd, true);
            addLane(false, top - ROAD_IN - LANE, -1, w, rnd, true);
        }
        if (bottom + ROAD_IN < h) {
            addLane(false, bottom + ROAD_IN + LANE, 1, w, rnd, true);
            addLane(false, bottom + ROAD_OUT - LANE, -1, w, rnd, true);
        }
    }

    private void drawPavingSeams(Graphics2D g, int w, int h, int left, int top, int right, int bottom) {
        g.setColor(new Color(0, 0, 0, 18));
        g.setStroke(new BasicStroke(1f));
        for (int y = 0; y < h; y += 16) {
            g.drawLine(left - BAND_OUT, y, left - PARK_EDGE, y);
            g.drawLine(right + PARK_EDGE, y, right + BAND_OUT, y);
        }
        for (int x = 0; x < w; x += 16) {
            g.drawLine(x, top - BAND_OUT, x, top - PARK_EDGE);
            g.drawLine(x, bottom + PARK_EDGE, x, bottom + BAND_OUT);
        }
    }

    private static boolean inside(int v, int[][] gaps) {
        for (int[] gap : gaps) if (v >= gap[0] && v <= gap[1]) return true;
        return false;
    }

    /** Zebra untuk menyeberangi jalan vertikal (garis sejajar arah lalu lintas). */
    private void zebraAcrossVertical(Graphics2D g, int roadX, int y) {
        g.setColor(new Color(240, 240, 232));
        for (int x = roadX + 4; x < roadX + ROAD_OUT - ROAD_IN - 5; x += 10) g.fillRect(x, y, 5, 18);
    }

    /** Zebra untuk menyeberangi jalan horizontal. */
    private void zebraAcrossHorizontal(Graphics2D g, int x, int roadY) {
        g.setColor(new Color(240, 240, 232));
        for (int y = roadY + 4; y < roadY + ROAD_OUT - ROAD_IN - 5; y += 10) g.fillRect(x, y, 18, 5);
    }

    private void drawParkEdge(Graphics2D g, int left, int top, int right, int bottom, int gateY, Random rnd) {
        // rumput tepi taman
        g.setColor(VERGE);
        g.fillRect(left - PARK_EDGE, top - PARK_EDGE, right - left + 2 * PARK_EDGE, bottom - top + 2 * PARK_EDGE);
        g.setColor(new Color(118, 170, 88));
        for (int i = 0; i < (right - left + bottom - top) / 6; i++) {
            int side = rnd.nextInt(4);
            double t = rnd.nextDouble();
            double x = side < 2 ? left - PARK_EDGE + t * (right - left + 2 * PARK_EDGE)
                    : (side == 2 ? left - PARK_EDGE + rnd.nextDouble() * 6 : right + PARK_EDGE - 6 + rnd.nextDouble() * 6);
            double y = side >= 2 ? top - PARK_EDGE + t * (bottom - top + 2 * PARK_EDGE)
                    : (side == 0 ? top - PARK_EDGE + rnd.nextDouble() * 6 : bottom + PARK_EDGE - 6 + rnd.nextDouble() * 6);
            g.fill(new Ellipse2D.Double(x, y, 2.5, 2.5));
        }

        // pagar kayu (tiang tiap 22 px, dua palang)
        int fx0 = left - FENCE, fy0 = top - FENCE, fx1 = right + FENCE, fy1 = bottom + FENCE;
        int gateHalf = 18;
        Color rail = new Color(133, 92, 58);
        Color post = new Color(96, 64, 40);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.setColor(new Color(0, 0, 0, 50));
        g.drawLine(fx0 + 2, fy0 + 2, fx1 + 2, fy0 + 2);
        g.drawLine(fx0 + 2, fy1 + 2, fx1 + 2, fy1 + 2);
        g.drawLine(fx1 + 2, fy0 + 2, fx1 + 2, fy1 + 2);
        g.setColor(rail);
        g.drawLine(fx0, fy0, fx1, fy0);
        g.drawLine(fx0, fy1, fx1, fy1);
        g.drawLine(fx1, fy0, fx1, fy1);
        g.drawLine(fx0, fy0, fx0, gateY - gateHalf);
        g.drawLine(fx0, gateY + gateHalf, fx0, fy1);
        g.setColor(post);
        for (int x = fx0; x <= fx1; x += 22) {
            g.fillRect(x - 2, fy0 - 2, 5, 5);
            g.fillRect(x - 2, fy1 - 2, 5, 5);
        }
        for (int y = fy0; y <= fy1; y += 22) {
            g.fillRect(fx1 - 2, y - 2, 5, 5);
            if (Math.abs(y - gateY) > gateHalf + 2) g.fillRect(fx0 - 2, y - 2, 5, 5);
        }

        // gerbang: dua pilar batu, daun pintu terbuka ke luar, jalan setapak dan pot bunga
        g.setColor(new Color(196, 170, 120));
        g.fillRect(left - PARK_EDGE, gateY - gateHalf + 4, PARK_EDGE, 2 * gateHalf - 8);
        g.setColor(new Color(170, 146, 100));
        for (int y = gateY - gateHalf + 8; y < gateY + gateHalf - 6; y += 7) {
            g.drawLine(left - PARK_EDGE, y, left, y);
        }
        g.setColor(rail);
        g.setStroke(new BasicStroke(2.5f));
        g.drawLine(fx0, gateY - gateHalf, fx0 - 12, gateY - gateHalf + 6);
        g.drawLine(fx0, gateY + gateHalf, fx0 - 12, gateY + gateHalf - 6);
        for (int s : new int[] { -1, 1 }) {
            int py = gateY + s * gateHalf;
            g.setColor(new Color(0, 0, 0, 60));
            g.fillRect(fx0 - 4, py - 4, 10, 10);
            g.setColor(new Color(158, 158, 150));
            g.fillRect(fx0 - 5, py - 5, 10, 10);
            g.setColor(new Color(200, 200, 192));
            g.fillRect(fx0 - 3, py - 3, 6, 6);
            // pot bunga di trotoar
            int potX = left - ROAD_IN + 2, potY = py + s * 6 - 5;
            g.setColor(new Color(150, 82, 56));
            g.fillOval(potX, potY, 10, 10);
            g.setColor(new Color(76, 150, 70));
            g.fillOval(potX + 1, potY + 1, 8, 8);
            g.setColor(s < 0 ? new Color(244, 143, 177) : new Color(255, 213, 79));
            g.fillOval(potX + 3, potY + 3, 4, 4);
        }
        // zebra cross dari gerbang ke seberang jalan
        g.setColor(new Color(240, 240, 232));
        for (int x = left - ROAD_OUT + 4; x < left - ROAD_IN - 5; x += 10) g.fillRect(x, gateY - 10, 5, 20);

        // papan nama taman di trotoar
        g.setFont(new Font("SansSerif", Font.BOLD, 9));
        String sign = "TAMAN";
        int sw = g.getFontMetrics().stringWidth(sign) + 8;
        int sx = left - ROAD_IN + 1, sy = gateY - gateHalf - 24;
        if (sw <= ROAD_IN - PARK_EDGE + 12) {
            Graphics2D s = (Graphics2D) g.create();
            s.translate(sx + 7, sy + 6);
            s.rotate(-Math.PI / 2);
            s.setColor(new Color(90, 60, 36));
            s.fillRoundRect(-sw / 2, -6, sw, 12, 4, 4);
            s.setColor(new Color(255, 248, 225));
            s.drawString(sign, -sw / 2 + 4, 3);
            s.dispose();
        }
    }

    private void drawStreetTrees(Graphics2D g, int w, int h, int left, int top, int right, int bottom, Random rnd) {
        int[][] hBands = { { top - BAND_OUT, top - PARK_EDGE }, { bottom + PARK_EDGE, bottom + BAND_OUT } };
        int[][] vBands = { { left - BAND_OUT, left - PARK_EDGE }, { right + PARK_EDGE, right + BAND_OUT } };
        for (int x : new int[] { left - BAND_OUT + 6, right + BAND_OUT - 6 }) {
            for (int y = 30; y < h; y += 68) {
                int ty = y + rnd.nextInt(10) - 5;
                if (!inside(y, hBands) && !nearJunction(x, ty, 14)) tree(g, x, ty, 8 + rnd.nextInt(3), rnd);
            }
        }
        for (int y : new int[] { top - BAND_OUT + 6, bottom + BAND_OUT - 6 }) {
            for (int x = 30; x < w; x += 68) {
                int tx = x + rnd.nextInt(10) - 5;
                if (!inside(x, vBands) && !nearJunction(tx, y, 14)) tree(g, tx, y, 8 + rnd.nextInt(3), rnd);
            }
        }
    }

    private void drawStreetLamps(Graphics2D g, int w, int h, int left, int top, int right, int bottom, int gateY) {
        int[][] hBands = { { top - BAND_OUT, top - PARK_EDGE }, { bottom + PARK_EDGE, bottom + BAND_OUT } };
        int[][] vBands = { { left - BAND_OUT, left - PARK_EDGE }, { right + PARK_EDGE, right + BAND_OUT } };
        for (int x : new int[] { left - PARK_EDGE - 4, right + PARK_EDGE + 4 }) {
            for (int y = 50; y < h; y += 110) {
                if (!inside(y, hBands) && Math.abs(y - gateY) > 30 && !nearJunction(x, y, 8)) lamp(g, x, y);
            }
        }
        for (int y : new int[] { top - PARK_EDGE - 4, bottom + PARK_EDGE + 4 }) {
            for (int x = 50; x < w; x += 110) {
                if (!inside(x, vBands) && !nearJunction(x, y, 8)) lamp(g, x, y);
            }
        }
    }

    private void lamp(Graphics2D g, int x, int y) {
        g.setColor(new Color(0, 0, 0, 45));
        g.fillOval(x - 2, y - 1, 7, 7);
        g.setColor(new Color(70, 74, 80));
        g.fillOval(x - 3, y - 3, 6, 6);
        g.setColor(new Color(255, 236, 160));
        g.fillOval(x - 1, y - 1, 3, 3);
    }

    private void tree(Graphics2D g, double cx, double cy, double r, Random rnd) {
        g.setColor(new Color(0, 0, 0, 50));
        g.fill(new Ellipse2D.Double(cx - r + 3, cy - r + 4, r * 2, r * 2));
        g.setColor(new Color(46, 110, 50));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setColor(new Color(70, 140, 64));
        g.fill(new Ellipse2D.Double(cx - r * 0.8, cy - r * 0.85, r * 1.3, r * 1.3));
        g.setColor(new Color(110, 175, 88));
        g.fill(new Ellipse2D.Double(cx - r * 0.55, cy - r * 0.6, r * 0.7, r * 0.6));
        if (rnd.nextInt(5) == 0) {
            g.setColor(new Color(255, 255, 255, 200));
            g.fill(new Ellipse2D.Double(cx + r * 0.2, cy - r * 0.1, 2.5, 2.5));
        }
    }

    // ---------------------------------------------------------------------------------------
    // Blok kota
    // ---------------------------------------------------------------------------------------

    private void fillDistrict(Graphics2D g, Rectangle r, Random rnd) {
        // jalan kecil membagi wilayah besar menjadi beberapa blok
        int nx = Math.max(1, r.width / 230);
        int ny = Math.max(1, r.height / 230);
        int half = LOCAL_STREET / 2;
        List<int[]> colSpans = new ArrayList<>();
        List<int[]> rowSpans = new ArrayList<>();
        int start = r.x;
        for (int k = 1; k < nx; k++) {
            int cx = r.x + r.width * k / nx;
            colSpans.add(new int[] { start, cx - half });
            drawLocalStreet(g, true, cx, r.y, r.y + r.height, rnd);
            start = cx + half;
        }
        colSpans.add(new int[] { start, r.x + r.width });
        start = r.y;
        for (int k = 1; k < ny; k++) {
            int cy = r.y + r.height * k / ny;
            rowSpans.add(new int[] { start, cy - half });
            drawLocalStreet(g, false, cy, r.x, r.x + r.width, rnd);
            start = cy + half;
        }
        rowSpans.add(new int[] { start, r.y + r.height });

        for (int[] c : colSpans) {
            for (int[] rw : rowSpans) {
                Rectangle block = new Rectangle(c[0] + 6, rw[0] + 6, c[1] - c[0] - 12, rw[1] - rw[0] - 12);
                if (block.width >= 20 && block.height >= 20) fillBlock(g, block, rnd);
            }
        }
    }

    private void drawLocalStreet(Graphics2D g, boolean vertical, int center, int from, int to, Random rnd) {
        int half = LOCAL_STREET / 2;
        g.setColor(SIDEWALK);
        if (vertical) g.fillRect(center - half, from, LOCAL_STREET, to - from);
        else g.fillRect(from, center - half, to - from, LOCAL_STREET);
        g.setColor(LOCAL_ASPHALT);
        if (vertical) g.fillRect(center - half + 4, from, LOCAL_STREET - 8, to - from);
        else g.fillRect(from, center - half + 4, to - from, LOCAL_STREET - 8);
        g.setColor(new Color(230, 230, 220, 160));
        g.setStroke(new BasicStroke(1.2f));
        for (int p = from; p < to; p += 20) {
            if (vertical) g.drawLine(center, p, center, Math.min(to, p + 9));
            else g.drawLine(p, center, Math.min(to, p + 9), center);
        }
        // Ujung jalan kecil yang tidak berada di tepi layar selalu bertemu jalan raya
        int limit = vertical ? height : width;
        boolean fromJoins = from > 0, toJoins = to < limit;
        int half4 = (LOCAL_STREET - 8) / 2;
        if (fromJoins) junctions.add(vertical ? new Rectangle(center - half4, from - WALK, half4 * 2, WALK)
                : new Rectangle(from - WALK, center - half4, WALK, half4 * 2));
        if (toJoins) junctions.add(vertical ? new Rectangle(center - half4, to, half4 * 2, WALK)
                : new Rectangle(to, center - half4, WALK, half4 * 2));

        // Mobil masuk dari jalan raya (atau dari luar layar), lewat jalan kecil, lalu belok ke jalan raya
        int n = rnd.nextDouble() < 0.65 ? 1 : 0;
        for (int i = 0; i < n; i++) {
            int dir = rnd.nextBoolean() ? 1 : -1;
            double[][] path = localPath(vertical, center, from, to, dir, fromJoins, toJoins);
            Car c = Car.random(vertical, center, dir, 0, 0, 0, 40 + rnd.nextDouble() * 20, rnd, false);
            c.setPath(path[0], path[1], rnd.nextDouble());
            cars.add(c);
        }
    }

    /**
     * Rute mobil jalan kecil. Lalu lintas lajur kiri: mobil berjalan di sisi kiri jalan kecil,
     * dan di persimpangan belok kiri ke lajur terdekat jalan raya (arahnya selalu searah lajur itu).
     */
    private double[][] localPath(boolean vertical, int center, int from, int to, int dir,
            boolean fromJoins, boolean toJoins) {
        // vektor arah di jalan kecil, dan sisi kiri dari arah itu (koordinat layar, y ke bawah)
        double sx = vertical ? 0 : dir, sy = vertical ? dir : 0;
        double lx = sy, ly = -sx;
        double cross = center + (vertical ? lx : ly) * LOCAL_LANE;
        int startEnd = dir > 0 ? from : to, endEnd = dir > 0 ? to : from;
        boolean startJoins = dir > 0 ? fromJoins : toJoins, endJoins = dir > 0 ? toJoins : fromJoins;
        List<double[]> pts = new ArrayList<>();

        if (startJoins) {
            double along = startEnd - dir * (WALK + LANE);          // lajur terdekat jalan raya asal
            double[] p0 = point(vertical, cross, along);
            double ex = -sy, ey = sx;                                 // arah jalan raya asal (kanan dari s)
            pts.add(offscreen(p0, -ex, -ey));
            pts.add(p0);
        } else {
            pts.add(point(vertical, cross, startEnd - dir * 50));
        }
        if (endJoins) {
            double along = endEnd + dir * (WALK + LANE);
            double[] p1 = point(vertical, cross, along);
            pts.add(p1);
            pts.add(offscreen(p1, lx, ly));                           // belok kiri ke lajur terdekat
        } else {
            pts.add(point(vertical, cross, endEnd + dir * 50));
        }
        double[] xs = new double[pts.size()], ys = new double[pts.size()];
        for (int i = 0; i < pts.size(); i++) {
            xs[i] = pts.get(i)[0];
            ys[i] = pts.get(i)[1];
        }
        return new double[][] { xs, ys };
    }

    private static double[] point(boolean vertical, double cross, double along) {
        return vertical ? new double[] { cross, along } : new double[] { along, cross };
    }

    /** Titik di luar layar dengan bergerak dari p searah (dx, dy). */
    private double[] offscreen(double[] p, double dx, double dy) {
        double x = p[0], y = p[1];
        if (dx > 0) x = width + 60;
        if (dx < 0) x = -60;
        if (dy > 0) y = height + 60;
        if (dy < 0) y = -60;
        return new double[] { x, y };
    }

    /** Aspal jalan kecil diteruskan memotong trotoar sampai jalan raya, dengan zebra cross. */
    private void drawJunctions(Graphics2D g) {
        for (Rectangle j : junctions) {
            g.setColor(LOCAL_ASPHALT);
            g.fillRect(j.x, j.y, j.width, j.height);
            g.setColor(new Color(240, 240, 232));
            boolean vertical = j.height == WALK && j.width != WALK;
            if (vertical) {
                for (int x = j.x + 2; x < j.x + j.width - 2; x += 7) g.fillRect(x, j.y + 4, 4, j.height - 8);
            } else {
                for (int y = j.y + 2; y < j.y + j.height - 2; y += 7) g.fillRect(j.x + 4, y, j.width - 8, 4);
            }
        }
    }

    private boolean nearJunction(double x, double y, double pad) {
        for (Rectangle j : junctions) {
            if (x > j.x - pad && x < j.x + j.width + pad && y > j.y - pad && y < j.y + j.height + pad) return true;
        }
        return false;
    }

    private void fillBlock(Graphics2D g, Rectangle b, Random rnd) {
        // kadang satu blok penuh jadi taman kota kecil
        if (rnd.nextDouble() < 0.12 && b.width * b.height < 40000) {
            pocketPark(g, b, rnd);
            return;
        }
        boolean alongX = b.width >= b.height;
        int length = alongX ? b.width : b.height;
        int depth = alongX ? b.height : b.width;
        int rows = depth > 130 ? 2 : 1;
        int rowDepth = (depth - (rows - 1) * 5) / rows;
        for (int row = 0; row < rows; row++) {
            int cursor = 0;
            while (length - cursor >= 18) {
                int lw = 38 + rnd.nextInt(70);
                if (length - cursor - lw < 30) lw = length - cursor;
                int offset = row * (rowDepth + 5);
                Rectangle lot = alongX
                        ? new Rectangle(b.x + cursor, b.y + offset, lw, rowDepth)
                        : new Rectangle(b.x + offset, b.y + cursor, rowDepth, lw);
                double pick = rnd.nextDouble();
                if (pick < 0.08 && lot.width >= 30 && lot.height >= 30) parkingLot(g, lot, rnd);
                else if (pick < 0.15) treeLot(g, lot, rnd);
                else building(g, lot, rnd);
                cursor += lw + 4 + rnd.nextInt(4);
            }
        }
    }

    private void building(Graphics2D g, Rectangle lot, Random rnd) {
        int x = lot.x + 1, y = lot.y + 1, w = lot.width - 2, h = lot.height - 2;
        if (w < 8 || h < 8) return;
        boolean glass = rnd.nextDouble() < 0.18;
        Color base = glass ? new Color(120, 170, 200) : ROOFS[rnd.nextInt(ROOFS.length)];
        int shadow = 3 + rnd.nextInt(5); // gedung tinggi = bayangan panjang

        g.setColor(new Color(0, 0, 0, 60));
        g.fillRect(x + shadow, y + shadow, w, h);
        if (glass) {
            g.setPaint(new GradientPaint(x, y, new Color(160, 205, 230), x + w, y + h, new Color(80, 125, 160)));
            g.fillRect(x, y, w, h);
            g.setColor(new Color(255, 255, 255, 70));
            g.setStroke(new BasicStroke(3f));
            g.drawLine(x + w / 4, y + h, x + w, y + h / 4);
            g.setColor(new Color(40, 70, 95, 90));
            g.setStroke(new BasicStroke(1f));
            for (int gx = x + 6; gx < x + w; gx += 6) g.drawLine(gx, y, gx, y + h);
        } else {
            g.setColor(base);
            g.fillRect(x, y, w, h);
        }
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(base.darker());
        g.drawRect(x, y, w - 1, h - 1);
        if (w > 16 && h > 16) {
            g.setColor(new Color(255, 255, 255, 45));
            g.drawRect(x + 3, y + 3, w - 7, h - 7);
        }

        if (glass || w < 18 || h < 18) {
            if (glass && rnd.nextDouble() < 0.5) addAntenna(g, x + w / 2, y + h / 2);
            return;
        }
        int detail = rnd.nextInt(6);
        switch (detail) {
            case 0: { // unit AC
                int n = 1 + rnd.nextInt(3);
                for (int i = 0; i < n; i++) {
                    int ax = x + 5 + rnd.nextInt(Math.max(1, w - 16));
                    int ay = y + 5 + rnd.nextInt(Math.max(1, h - 15));
                    g.setColor(new Color(0, 0, 0, 50));
                    g.fillRect(ax + 1, ay + 2, 8, 7);
                    g.setColor(new Color(200, 204, 208));
                    g.fillRect(ax, ay, 8, 7);
                    g.setColor(new Color(110, 116, 122));
                    g.drawOval(ax + 2, ay + 1, 4, 4);
                }
                break;
            }
            case 1: { // tandon air
                int tx = x + w - 14, ty = y + 4;
                g.setColor(new Color(0, 0, 0, 55));
                g.fillOval(tx + 2, ty + 3, 10, 10);
                g.setColor(new Color(70, 120, 180));
                g.fillOval(tx, ty, 10, 10);
                g.setColor(new Color(140, 190, 235));
                g.fillOval(tx + 2, ty + 2, 4, 4);
                break;
            }
            case 2: { // panel surya
                g.setColor(new Color(36, 52, 92));
                int pw = Math.min(w - 10, 30), ph = Math.min(h - 10, 18);
                g.fillRect(x + 5, y + 5, pw, ph);
                g.setColor(new Color(110, 140, 200, 140));
                g.setStroke(new BasicStroke(1f));
                for (int px = x + 5; px < x + 5 + pw; px += 5) g.drawLine(px, y + 5, px, y + 5 + ph);
                g.drawLine(x + 5, y + 5 + ph / 2, x + 5 + pw, y + 5 + ph / 2);
                break;
            }
            case 3: { // taman atap
                g.setColor(new Color(96, 156, 80));
                g.fillRoundRect(x + 5, y + 5, w - 10, h - 10, 8, 8);
                for (int i = 0; i < 3; i++) {
                    g.setColor(new Color(60, 120, 56));
                    g.fillOval(x + 6 + rnd.nextInt(Math.max(1, w - 18)), y + 6 + rnd.nextInt(Math.max(1, h - 18)), 8, 8);
                }
                break;
            }
            case 4: { // helipad / jendela atap
                if (w >= 46 && h >= 46) {
                    int cx = x + w / 2, cy = y + h / 2;
                    g.setColor(new Color(90, 94, 98));
                    g.fillOval(cx - 15, cy - 15, 30, 30);
                    g.setColor(new Color(255, 214, 0));
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawOval(cx - 13, cy - 13, 26, 26);
                    g.setColor(Color.WHITE);
                    g.setFont(new Font("SansSerif", Font.BOLD, 13));
                    g.drawString("H", cx - 4, cy + 5);
                    addAntenna(g, x + 4, y + 4);
                } else {
                    g.setColor(new Color(170, 210, 230));
                    for (int sx = x + 5; sx + 6 < x + w - 4; sx += 9) g.fillRect(sx, y + h / 2 - 3, 6, 6);
                }
                break;
            }
            default:
                if (rnd.nextBoolean()) addAntenna(g, x + w / 2, y + h / 2);
                break;
        }
    }

    private void addAntenna(Graphics2D g, int x, int y) {
        g.setColor(new Color(60, 60, 64));
        g.fillOval(x - 2, y - 2, 4, 4);
        antennas.add(new Point(x, y));
    }

    private void parkingLot(Graphics2D g, Rectangle lot, Random rnd) {
        g.setColor(new Color(96, 100, 104));
        g.fillRect(lot.x, lot.y, lot.width, lot.height);
        g.setColor(new Color(235, 235, 225, 200));
        g.setStroke(new BasicStroke(1f));
        boolean alongX = lot.width >= lot.height;
        int len = alongX ? lot.width : lot.height;
        for (int p = 4; p < len - 4; p += 20) {
            if (alongX) g.drawLine(lot.x + p, lot.y + 2, lot.x + p, lot.y + Math.min(lot.height - 2, 34));
            else g.drawLine(lot.x + 2, lot.y + p, lot.x + Math.min(lot.width - 2, 34), lot.y + p);
            if (rnd.nextDouble() < 0.6 && p + 18 < len) {
                Car parked = alongX
                        ? Car.random(true, lot.x + p + 10, rnd.nextBoolean() ? 1 : -1, 0, 0, lot.y + 18, 0, rnd, false)
                        : Car.random(false, lot.y + p + 10, rnd.nextBoolean() ? 1 : -1, 0, 0, lot.x + 18, 0, rnd, false);
                parked.draw(g);
            }
        }
    }

    private void treeLot(Graphics2D g, Rectangle lot, Random rnd) {
        g.setColor(new Color(124, 176, 94));
        g.fillRoundRect(lot.x, lot.y, lot.width, lot.height, 8, 8);
        int n = Math.max(1, lot.width * lot.height / 500);
        for (int i = 0; i < n; i++) {
            tree(g, lot.x + 6 + rnd.nextDouble() * Math.max(1, lot.width - 12),
                    lot.y + 6 + rnd.nextDouble() * Math.max(1, lot.height - 12), 6 + rnd.nextDouble() * 3, rnd);
        }
    }

    private void pocketPark(Graphics2D g, Rectangle b, Random rnd) {
        g.setColor(new Color(128, 182, 98));
        g.fillRoundRect(b.x, b.y, b.width, b.height, 14, 14);
        g.setColor(new Color(214, 196, 150));
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(b.x + 6, b.y + 6, b.x + b.width - 6, b.y + b.height - 6);
        g.drawLine(b.x + b.width - 6, b.y + 6, b.x + 6, b.y + b.height - 6);
        int cx = b.x + b.width / 2, cy = b.y + b.height / 2;
        int fr = Math.min(14, Math.min(b.width, b.height) / 4);
        g.setColor(new Color(176, 170, 160));
        g.fillOval(cx - fr - 3, cy - fr - 3, (fr + 3) * 2, (fr + 3) * 2);
        g.setColor(new Color(100, 170, 220));
        g.fillOval(cx - fr, cy - fr, fr * 2, fr * 2);
        g.setColor(new Color(220, 240, 255));
        g.fillOval(cx - 2, cy - 2, 4, 4);
        int n = Math.max(2, b.width * b.height / 1400);
        for (int i = 0; i < n; i++) {
            double tx = b.x + 8 + rnd.nextDouble() * (b.width - 16);
            double ty = b.y + 8 + rnd.nextDouble() * (b.height - 16);
            if (Math.hypot(tx - cx, ty - cy) > fr + 10) tree(g, tx, ty, 6 + rnd.nextDouble() * 4, rnd);
        }
    }

    // ---------------------------------------------------------------------------------------
    // Objek bergerak
    // ---------------------------------------------------------------------------------------

    private void addLane(boolean vertical, int center, int dir, int length, Random rnd, boolean mainRoad) {
        double min = -60, max = length + 60;
        double speed = 55 + rnd.nextDouble() * 45;
        int n = Math.max(1, (int) ((max - min) / (260 + rnd.nextInt(140))));
        double spacing = (max - min) / n;
        for (int i = 0; i < n; i++) {
            double pos = min + i * spacing + rnd.nextDouble() * spacing * 0.25;
            cars.add(Car.random(vertical, center, dir, min, max, pos, speed, rnd, mainRoad));
        }
    }

    private void addWalkers(int w, int h, int left, int top, int right, int bottom, Random rnd) {
        int[][] verticalPaths = {
                { left - BAND_OUT + 12, h }, { left - ROAD_IN + 9, h },
                { right + ROAD_IN - 9, h }, { right + BAND_OUT - 12, h } };
        int[][] horizontalPaths = {
                { top - BAND_OUT + 12, w }, { top - ROAD_IN + 9, w },
                { bottom + ROAD_IN - 9, w }, { bottom + BAND_OUT - 12, w } };
        for (int[] p : verticalPaths) {
            if (p[0] < -10 || p[0] > w + 10) continue;
            int n = Math.max(1, p[1] / 95);
            for (int i = 0; i < n; i++) walkers.add(Walker.random(true, p[0], p[1], rnd));
        }
        for (int[] p : horizontalPaths) {
            if (p[0] < -10 || p[0] > h + 10) continue;
            int n = Math.max(1, p[1] / 95);
            for (int i = 0; i < n; i++) walkers.add(Walker.random(false, p[0], p[1], rnd));
        }
    }

    private static final class Car {
        final boolean vertical;
        final double lane;
        final int dir;
        final double min, max, speed;
        final int type; // 0 mobil, 1 motor, 2 bus
        final Color color;
        double pos;
        double waited;
        // rute berbelok (mobil jalan kecil); null = lurus di satu lajur
        double[] px, py, cum;

        Car(boolean vertical, double lane, int dir, double min, double max, double pos, double speed, int type, Color color) {
            this.vertical = vertical;
            this.lane = lane;
            this.dir = dir;
            this.min = min;
            this.max = max;
            this.pos = pos;
            this.speed = speed;
            this.type = type;
            this.color = color;
        }

        static Car random(boolean vertical, double lane, int dir, double min, double max, double pos, double speed,
                Random rnd, boolean mainRoad) {
            double p = rnd.nextDouble();
            int type = p < 0.25 ? 1 : (mainRoad && p > 0.94 ? 2 : 0);
            Color c = type == 2 ? (rnd.nextBoolean() ? new Color(255, 179, 0) : new Color(198, 40, 40))
                    : CAR_COLORS[rnd.nextInt(CAR_COLORS.length)];
            return new Car(vertical, lane, dir, min, max, pos, speed, type, c);
        }

        void setPath(double[] xs, double[] ys, double startFraction) {
            px = xs;
            py = ys;
            cum = new double[xs.length];
            for (int i = 1; i < xs.length; i++) cum[i] = cum[i - 1] + Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
            pos = startFraction * cum[cum.length - 1];
        }

        void update(double dt) {
            if (px != null) {
                pos += speed * dt;
                if (pos > cum[cum.length - 1]) pos = 0;
                return;
            }
            pos += dir * speed * dt;
            if (dir > 0 && pos > max) pos = min;
            if (dir < 0 && pos < min) pos = max;
        }

        private static double heading(double dx, double dy) {
            return Math.atan2(dx, -dy); // 0 = menghadap ke atas
        }

        double halfLength() {
            return type == 2 ? 32 : (type == 1 ? 12 : 17);
        }

        /** Posisi dan arah hadap saat ini: {x, y, sudut}. */
        double[] pose() {
            if (px == null) {
                double angle = vertical ? (dir < 0 ? 0 : Math.PI) : (dir > 0 ? Math.PI / 2 : -Math.PI / 2);
                return vertical ? new double[] { lane, pos, angle } : new double[] { pos, lane, angle };
            }
            int i = 1;
            while (i < cum.length - 1 && cum[i] < pos) i++;
            double seg = cum[i] - cum[i - 1];
            double t = seg <= 0 ? 0 : (pos - cum[i - 1]) / seg;
            double angle = heading(px[i] - px[i - 1], py[i] - py[i - 1]);
            // putar halus menjelang dan sesudah belokan
            double toCorner = cum[i] - pos;
            if (i < cum.length - 1 && toCorner < 14) {
                double next = heading(px[i + 1] - px[i], py[i + 1] - py[i]);
                angle += Math.atan2(Math.sin(next - angle), Math.cos(next - angle)) * (1 - toCorner / 14) * 0.5;
            }
            double fromCorner = pos - cum[i - 1];
            if (i > 1 && fromCorner < 14) {
                double prev = heading(px[i - 1] - px[i - 2], py[i - 1] - py[i - 2]);
                angle += Math.atan2(Math.sin(prev - angle), Math.cos(prev - angle)) * (1 - fromCorner / 14) * 0.5;
            }
            return new double[] { px[i - 1] + (px[i] - px[i - 1]) * t, py[i - 1] + (py[i] - py[i - 1]) * t, angle };
        }

        void draw(Graphics2D g) {
            Graphics2D c = (Graphics2D) g.create();
            c.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double[] p = pose();
            c.translate(p[0], p[1]);
            double angle = p[2];
            c.rotate(angle);
            if (type == 1) {
                c.scale(1.3, 1.3);
                drawMotorcycle(c);
            }
            else if (type == 2) drawBus(c);
            else drawCar(c);
            c.dispose();
        }

        private void drawCar(Graphics2D c) {
            double w = 19, l = 34;
            c.setColor(new Color(0, 0, 0, 70));
            c.fill(new RoundRectangle2D.Double(-w / 2 + 2, -l / 2 + 3, w, l, 7, 7));
            c.setColor(color);
            c.fill(new RoundRectangle2D.Double(-w / 2, -l / 2, w, l, 7, 7));
            c.setColor(new Color(40, 56, 78));
            c.fill(new RoundRectangle2D.Double(-w / 2 + 2, -l / 2 + 5, w - 4, 6, 3, 3)); // kaca depan
            c.fill(new RoundRectangle2D.Double(-w / 2 + 2.5, l / 2 - 8, w - 5, 4, 3, 3)); // kaca belakang
            c.setColor(color.brighter());
            c.fill(new RoundRectangle2D.Double(-w / 2 + 2.5, -l / 2 + 11, w - 5, 8, 3, 3)); // atap
            c.setColor(new Color(255, 245, 180));
            c.fill(new Ellipse2D.Double(-w / 2 + 1, -l / 2, 3, 2.5));
            c.fill(new Ellipse2D.Double(w / 2 - 4, -l / 2, 3, 2.5));
            c.setColor(new Color(220, 30, 30));
            c.fill(new Ellipse2D.Double(-w / 2 + 1, l / 2 - 2.5, 3, 2));
            c.fill(new Ellipse2D.Double(w / 2 - 4, l / 2 - 2.5, 3, 2));
        }

        private void drawMotorcycle(Graphics2D c) {
            c.setColor(new Color(0, 0, 0, 70));
            c.fill(new Ellipse2D.Double(-2, -7, 6, 16));
            c.setColor(new Color(40, 40, 44));
            c.fill(new RoundRectangle2D.Double(-2.5, -8, 5, 16, 4, 4));
            c.setColor(new Color(255, 245, 180));
            c.fill(new Ellipse2D.Double(-1.5, -9, 3, 2));
            c.setColor(color);
            c.fill(new Ellipse2D.Double(-4, -2, 8, 8)); // helm pengendara
            c.setColor(new Color(255, 255, 255, 120));
            c.fill(new Ellipse2D.Double(-2.5, -1, 3, 3));
        }

        private void drawBus(Graphics2D c) {
            double w = 22, l = 64;
            c.setColor(new Color(0, 0, 0, 70));
            c.fill(new RoundRectangle2D.Double(-w / 2 + 2, -l / 2 + 3, w, l, 5, 5));
            c.setColor(color);
            c.fill(new RoundRectangle2D.Double(-w / 2, -l / 2, w, l, 5, 5));
            c.setColor(new Color(40, 56, 78));
            c.fill(new RoundRectangle2D.Double(-w / 2 + 2, -l / 2 + 2, w - 4, 5, 2, 2));
            c.setColor(new Color(225, 228, 232));
            c.fill(new RoundRectangle2D.Double(-4, -l / 2 + 12, 8, 7, 2, 2)); // AC atap
            c.fill(new RoundRectangle2D.Double(-4, l / 2 - 18, 8, 7, 2, 2));
            c.setColor(new Color(255, 245, 180));
            c.fill(new Ellipse2D.Double(-w / 2 + 1, -l / 2, 3, 2));
            c.fill(new Ellipse2D.Double(w / 2 - 4, -l / 2, 3, 2));
        }
    }

    private static final class Walker {
        final boolean vertical;
        final double line;
        final double length;
        final double speed;
        final Color shirt;
        final Color hair;
        final double phase;
        int dir;
        double pos;

        Walker(boolean vertical, double line, double length, double pos, int dir, double speed, Color shirt, Color hair,
                double phase) {
            this.vertical = vertical;
            this.line = line;
            this.length = length;
            this.pos = pos;
            this.dir = dir;
            this.speed = speed;
            this.shirt = shirt;
            this.hair = hair;
            this.phase = phase;
        }

        static Walker random(boolean vertical, double line, double length, Random rnd) {
            Color hair = rnd.nextInt(4) == 0 ? new Color(120, 80, 50) : new Color(40, 30, 26);
            return new Walker(vertical, line + (rnd.nextDouble() - 0.5) * 6, length, rnd.nextDouble() * length,
                    rnd.nextBoolean() ? 1 : -1, 14 + rnd.nextDouble() * 14, SHIRTS[rnd.nextInt(SHIRTS.length)], hair,
                    rnd.nextDouble() * Math.PI * 2);
        }

        void update(double dt) {
            pos += dir * speed * dt;
            if (pos > length + 20) pos = -20;
            if (pos < -20) pos = length + 20;
        }

        void draw(Graphics2D g, double time) {
            double sway = Math.sin(time * 9 + phase) * 0.9;
            double x = vertical ? line + sway : pos;
            double y = vertical ? pos : line + sway;
            Graphics2D p = (Graphics2D) g.create();
            p.translate(x, y);
            p.scale(1.3, 1.3);
            p.translate(-x, -y);
            g = p;
            g.setColor(new Color(0, 0, 0, 55));
            g.fill(new Ellipse2D.Double(x - 3, y - 1, 8, 6));
            g.setColor(shirt);
            if (vertical) g.fill(new Ellipse2D.Double(x - 4, y - 2.5, 8, 5));
            else g.fill(new Ellipse2D.Double(x - 2.5, y - 4, 5, 8));
            g.setColor(new Color(240, 200, 160));
            g.fill(new Ellipse2D.Double(x - 2.5, y - 2.5, 5, 5));
            g.setColor(hair);
            g.fill(new Ellipse2D.Double(x - 2.2, y - 2.5, 4.4, 3.2));
            p.dispose();
        }
    }

    private static final class Cloud {
        double x, y;
        final double w, h, speed;

        Cloud(double x, double y, double w, double h, double speed) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.speed = speed;
        }

        void update(double dt, int screenWidth) {
            x += speed * dt;
            if (x - w > screenWidth) x = -w * 1.2;
        }

        void draw(Graphics2D g) {
            Graphics2D c = (Graphics2D) g.create();
            c.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.10f));
            c.setColor(new Color(20, 30, 40));
            c.fill(new Ellipse2D.Double(x - w / 2, y - h / 2, w, h));
            c.fill(new Ellipse2D.Double(x - w * 0.15, y - h * 0.75, w * 0.6, h * 0.8));
            c.fill(new Ellipse2D.Double(x - w * 0.6, y - h * 0.3, w * 0.5, h * 0.6));
            c.dispose();
        }
    }
}
