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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public final class BfsFinder implements PathFinder {
    @Override
    public List<Cell> path(Maze maze, Cell from, Cell to) {
        // TODO C: FIFO frontier, discovery record, parents, then route reconstruction.
        if (!maze.open(from) || !maze.open(to)) return List.of();

        Queue<Cell> frontier = new ArrayDeque<>();
        Map<Cell, Cell> parent = new HashMap<>(); // also serves as the discovery record
        frontier.add(from);
        parent.put(from, null);

        while (!frontier.isEmpty()) {
            Cell current = frontier.remove();
            if (current.equals(to)) break;
            for (Cell next : maze.neighbours(current)) {
                if (!parent.containsKey(next)) {
                    parent.put(next, current);
                    frontier.add(next);
                }
            }
        }

        if (!parent.containsKey(to)) return List.of();

        List<Cell> route = new ArrayList<>();
        for (Cell c = to; c != null; c = parent.get(c)) {
            route.add(c);
        }
        Collections.reverse(route);
        return List.copyOf(route);
    }
}
