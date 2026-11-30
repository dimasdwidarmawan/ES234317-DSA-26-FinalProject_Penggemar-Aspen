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

import java.util.ArrayList;
import java.util.List;

public final class Maze {
    /**
     * Fixed direction order used everywhere: up, down, left, right.
     * BFS expands neighbours in this order, so it also decides which hint
     * wins when two shortest routes have the same length.
     */
    private static final int[][] DIRECTIONS = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };

    private final List<String> rows;
    private final Cell start;
    private final Cell exit;

    public Maze(String... lines) {
        rows = List.of(lines);
        if (rows.isEmpty() || rows.get(0).isEmpty()) {
            throw new IllegalArgumentException("Supply a non-empty map.");
        }
        Cell s = null;
        Cell e = null;
        for (int r = 0; r < height(); r++) {
            String line = rows.get(r);
            if (line.length() != width() || !line.matches("[.#SE]+")) {
                throw new IllegalArgumentException("Check row widths and map symbols.");
            }
            for (int c = 0; c < width(); c++) {
                char symbol = line.charAt(c);
                if (symbol == 'S') {
                    if (s != null)
                        throw new IllegalArgumentException("Multiple starts.");
                    s = new Cell(r, c);
                }
                if (symbol == 'E') {
                    if (e != null)
                        throw new IllegalArgumentException("Multiple exits.");
                    e = new Cell(r, c);
                }
            }
        }
        if (s == null || e == null)
            throw new IllegalArgumentException("Require S and E.");
        start = s;
        exit = e;
    }

    public int height() {
        return rows.size();
    }

    public int width() {
        return rows.get(0).length();
    }

    public Cell start() {
        return start;
    }

    public Cell exit() {
        return exit;
    }

    public boolean open(Cell p) {
        return p.row() >= 0 && p.row() < height() && p.col() >= 0 && p.col() < width()
                && rows.get(p.row()).charAt(p.col()) != '#';
    }

    /**
     * Legal destinations one move from an open cell, in the order up, down, left,
     * right.
     * A wall or out-of-bounds origin has no neighbours. Every edge is undirected:
     * if q is a neighbour of p, then p is a neighbour of q.
     */
    public List<Cell> neighbours(Cell p) {
        if (!open(p))
            return List.of();
        List<Cell> result = new ArrayList<>(4);
        for (int[] d : DIRECTIONS) {
            Cell q = p.offset(d[0], d[1]);
            if (open(q))
                result.add(q);
        }
        return List.copyOf(result);
    }
}