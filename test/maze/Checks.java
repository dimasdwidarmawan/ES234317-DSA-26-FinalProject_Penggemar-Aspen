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

/**
 * Executable checks, runnable without opening a window.
 *
 *   java -cp out maze.Checks              supplied model checks only
 *   java -cp out maze.Checks milestones   every milestone, stops at the first failure
 */
public final class Checks {
    private static int passed = 0;

    static void require(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        passed++;
    }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        supplied();
        System.out.println("Supplied model checks passed.");
        if (args.length == 0) return;
        todoA();
        System.out.println("A  Maze.neighbours        passed");
        todoB();
        System.out.println("B  GameState.move         passed");
        System.out.println("All " + passed + " checks passed.");
    }

    // supplied
    static void supplied() {
        Maze m = new Maze("S#E", "...");
        GameState g = new GameState(m, new BfsFinder());
        require(!m.open(new Cell(0, 1)), "wall");
        require(!m.open(new Cell(-1, 0)), "boundary");
        require(m.open(m.exit()), "exit is walkable");
        require(g.moves() == 0 && g.player().equals(m.start()), "initial state");
    }

    // TODO A
    static void todoA() {
        Maze m = new Maze("S#E", "...");
        require(m.neighbours(m.start()).equals(List.of(new Cell(1, 0))), "A: corner (0,0) has only (1,0)");
        require(m.neighbours(new Cell(1, 1)).equals(List.of(new Cell(1, 0), new Cell(1, 2))),
                "A: corridor (1,1) -> left, right in fixed order");
        require(m.neighbours(new Cell(0, 1)).isEmpty(), "A: wall origin has no neighbours");
        require(m.neighbours(new Cell(-1, 0)).isEmpty(), "A: out-of-bounds origin has no neighbours");

        Maze demo = MazeApp.DEMO;
        require(demo.neighbours(new Cell(0, 2)).equals(List.of(new Cell(1, 2), new Cell(0, 1))),
                "A: DEMO (0,2) order is up, down, left, right");
        require(demo.neighbours(new Cell(4, 3)).equals(List.of(new Cell(3, 3), new Cell(4, 2), new Cell(4, 4))),
                "A: DEMO junction (4,3)");
        // Every legal edge works in both directions.
        for (int r = 0; r < demo.height(); r++) {
            for (int c = 0; c < demo.width(); c++) {
                Cell p = new Cell(r, c);
                for (Cell q : demo.neighbours(p)) {
                    require(demo.neighbours(q).contains(p), "A: edge " + p + "-" + q + " is undirected");
                    require(Math.abs(p.row() - q.row()) + Math.abs(p.col() - q.col()) == 1, "A: orthogonal step");
                }
            }
        }
    }

    // TODO B
    static void todoB() {
        Maze m = new Maze("S#E", "...");
        GameState g = new GameState(m, new BfsFinder());
        require(!g.move(0, 1) && g.moves() == 0, "B: wall leaves state unchanged");
        require(!g.move(-1, 0) && g.player().equals(m.start()), "B: boundary leaves state unchanged");
        require(g.move(1, 0) && g.moves() == 1 && g.player().equals(new Cell(1, 0)), "B: legal move");

        Maze se = new Maze("SE");
        GameState s = new GameState(se, new BfsFinder());
        require(!s.move(0, -1) && s.moves() == 0, "B: left from start has no effect");
        require(!s.move(1, 1) && s.moves() == 0, "B: diagonal attempt has no effect");
        require(!s.move(0, 2) && s.moves() == 0, "B: two-square jump has no effect");
        require(s.move(0, 1) && s.won() && s.moves() == 1, "B: right wins in one move");
        require(!s.move(0, -1) && s.won() && s.moves() == 1, "B: moves after victory are ignored");
        s.reset();
        require(s.player().equals(se.start()) && s.moves() == 0 && !s.won(), "B: restart restores start and zero moves");
    }

    // helper
    /** Endpoints, every consecutive step is a legal edge, and the expected number of moves. */
    static boolean validRoute(Maze m, List<Cell> route, Cell from, Cell to, int moves) {
        if (route.size() != moves + 1) return false;
        if (!route.get(0).equals(from) || !route.get(route.size() - 1).equals(to)) return false;
        for (int i = 1; i < route.size(); i++) {
            if (!m.neighbours(route.get(i - 1)).contains(route.get(i))) return false;
        }
        return true;
    }
}
