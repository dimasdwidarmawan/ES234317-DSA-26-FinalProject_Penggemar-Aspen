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

import java.util.List;

public final class GameState {
    private final Maze maze;
    private final PathFinder finder;
    private Cell player;
    private int moves;

    public GameState(Maze maze, PathFinder finder) {
        this.maze = maze;
        this.finder = finder;
        reset();
    }

    public Maze maze() { return maze; }
    public Cell player() { return player; }
    public int moves() { return moves; }
    public boolean won() { return player.equals(maze.exit()); }

    public void reset() {
        player = maze.start();
        moves = 0;
    }

    /**
     * Return true only when the move is applied.
     * Rejected: after victory, diagonal or zero steps, walls and boundaries.
     * A rejected move leaves position and move count unchanged.
     */
    public boolean move(int dr, int dc) {
        if (won()) return false;
        if (Math.abs(dr) + Math.abs(dc) != 1) return false;
        Cell next = player.offset(dr, dc);
        if (!maze.neighbours(player).contains(next)) return false;
        player = next;
        moves++;
        return true;
    }

    /** Shortest route from the CURRENT position to the exit. Does not change the state. */
    public List<Cell> route() { return finder.path(maze, player, maze.exit()); }
}