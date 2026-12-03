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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Membuat peta taman acak yang SELALU bisa diselesaikan.
 *
 * 1. Recursive backtracker (DFS acak) mengukir lorong pada sel ganjil. Hasilnya
 *    "perfect maze": setiap sel terbuka terhubung ke sel lain, jadi pasti ada jalan.
 * 2. Beberapa dinding tambahan dibuka untuk membuat jalur alternatif (loop). Membuka
 *    dinding tidak pernah memutus jalan, jadi peta tetap bisa diselesaikan.
 * 3. S diletakkan di pojok kiri atas, E di sel terbuka yang PALING JAUH dari S
 *    (dihitung dengan BFS) agar permainan tetap menantang.
 * 4. Sebagai pengaman terakhir, BfsFinder harus menemukan rute S -> E; jika tidak,
 *    peta dibuat ulang.
 */
public final class MazeGenerator {
    private static final int[][] DIRS = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };

    private final Random rand;

    public MazeGenerator() { this(new Random()); }

    public MazeGenerator(Random rand) { this.rand = rand; }

    /** Lebar dan tinggi harus ganjil dan minimal 5. */
    public String[] generate(int width, int height) {
        if (width < 5 || height < 5 || width % 2 == 0 || height % 2 == 0) {
            throw new IllegalArgumentException("Width and height must be odd and >= 5.");
        }
        while (true) {
            String[] rows = attempt(width, height);
            Maze maze = new Maze(rows);
            if (!new BfsFinder().path(maze, maze.start(), maze.exit()).isEmpty()) {
                return rows;
            }
        }
    }

    private String[] attempt(int w, int h) {
        char[][] g = new char[h][w];
        for (char[] row : g) java.util.Arrays.fill(row, '#');

        // 1. DFS acak dari (1,1)
        Deque<int[]> stack = new ArrayDeque<>();
        g[1][1] = '.';
        stack.push(new int[] { 1, 1 });
        while (!stack.isEmpty()) {
            int[] cur = stack.peek();
            List<int[]> options = new ArrayList<>();
            for (int[] d : DIRS) {
                int nr = cur[0] + d[0] * 2, nc = cur[1] + d[1] * 2;
                if (nr > 0 && nr < h - 1 && nc > 0 && nc < w - 1 && g[nr][nc] == '#') {
                    options.add(new int[] { nr, nc, cur[0] + d[0], cur[1] + d[1] });
                }
            }
            if (options.isEmpty()) {
                stack.pop();
                continue;
            }
            int[] pick = options.get(rand.nextInt(options.size()));
            g[pick[2]][pick[3]] = '.';
            g[pick[0]][pick[1]] = '.';
            stack.push(new int[] { pick[0], pick[1] });
        }

        // 2. Buka sebagian dinding pemisah agar ada beberapa jalur alternatif
        List<int[]> walls = new ArrayList<>();
        for (int r = 1; r < h - 1; r++) {
            for (int c = 1; c < w - 1; c++) {
                if (g[r][c] != '#') continue;
                boolean horizontal = g[r][c - 1] == '.' && g[r][c + 1] == '.' && g[r - 1][c] == '#' && g[r + 1][c] == '#';
                boolean vertical = g[r - 1][c] == '.' && g[r + 1][c] == '.' && g[r][c - 1] == '#' && g[r][c + 1] == '#';
                if (horizontal || vertical) walls.add(new int[] { r, c });
            }
        }
        Collections.shuffle(walls, rand);
        int extra = Math.max(1, walls.size() / 12);
        for (int i = 0; i < extra && i < walls.size(); i++) {
            g[walls.get(i)[0]][walls.get(i)[1]] = '.';
        }

        // 3. S di (1,1), E di sel terbuka terjauh dari S (jarak BFS)
        int[][] dist = new int[h][w];
        for (int[] row : dist) java.util.Arrays.fill(row, -1);
        Deque<int[]> queue = new ArrayDeque<>();
        dist[1][1] = 0;
        queue.add(new int[] { 1, 1 });
        int[] far = { 1, 1 };
        while (!queue.isEmpty()) {
            int[] cur = queue.remove();
            if (dist[cur[0]][cur[1]] > dist[far[0]][far[1]]) far = cur;
            for (int[] d : DIRS) {
                int nr = cur[0] + d[0], nc = cur[1] + d[1];
                if (g[nr][nc] == '.' && dist[nr][nc] < 0) {
                    dist[nr][nc] = dist[cur[0]][cur[1]] + 1;
                    queue.add(new int[] { nr, nc });
                }
            }
        }
        g[1][1] = 'S';
        g[far[0]][far[1]] = 'E';

        String[] rows = new String[h];
        for (int r = 0; r < h; r++) rows[r] = new String(g[r]);
        return rows;
    }
}
