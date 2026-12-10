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
        todoC();
        System.out.println("C  BfsFinder.path         passed");
        hintRoute();
        System.out.println("   GameState.route        passed");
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

    // TODO C
    static void todoC() {
        BfsFinder bfs = new BfsFinder();

        // S#E / ... : satu-satunya rute adalah memutar lewat baris bawah (4 langkah)
        Maze detour = new Maze("S#E", "...");
        List<Cell> r = bfs.path(detour, detour.start(), detour.exit());
        require(validRoute(detour, r, detour.start(), detour.exit(), 4), "C: S#E/... four-move detour");
        require(r.get(1).equals(new Cell(1, 0)), "C: S#E/... first step from (0,0) is down");

        // S. / .E : ada loop; kedua langkah pertama sah, pencarian tetap berhenti
        Maze loop = new Maze("S.", ".E");
        List<Cell> l = bfs.path(loop, loop.start(), loop.exit());
        require(validRoute(loop, l, loop.start(), loop.exit(), 2), "C: S./.E two-move shortest path despite the cycle");
        require(l.get(1).equals(new Cell(0, 1)) || l.get(1).equals(new Cell(1, 0)), "C: S./.E either first step is legal");
        // urutan arah atas, bawah, kiri, kanan -> (1,0) ditemukan lebih dulu daripada (0,1)
        require(l.get(1).equals(new Cell(1, 0)), "C: S./.E tie-break follows direction order (down before right)");

        // S#E (satu baris) : exit tidak terjangkau -> rute kosong
        Maze blocked = new Maze("S#E");
        require(bfs.path(blocked, blocked.start(), blocked.exit()).isEmpty(), "C: S#E unreachable exit gives empty route");

        // titik awal = titik tujuan -> rute berisi satu sel, 0 langkah
        Cell c = new Cell(1, 1);
        require(bfs.path(detour, c, c).equals(List.of(c)), "C: equal endpoints give a singleton route");
        require(validRoute(detour, bfs.path(detour, c, c), c, c, 0), "C: singleton route has zero moves");

        // DEMO: rute terpendek dari pintu masuk 11 langkah, dan rute itu sah
        Maze demo = MazeApp.DEMO;
        List<Cell> d = bfs.path(demo, demo.start(), demo.exit());
        require(validRoute(demo, d, demo.start(), demo.exit(), 11), "C: DEMO shortest route is 11 moves");

        // Lorong lurus vertikal: rute 2 langkah
        Maze garden = new Maze("###", "#S#", "#.#", "#E#", "###");
        require(validRoute(garden, bfs.path(garden, garden.start(), garden.exit()), garden.start(), garden.exit(), 2),
                "C: straight corridor");

        // State pencarian lokal per panggilan: memanggil dua kali memberi hasil yang sama
        require(bfs.path(detour, detour.start(), detour.exit()).equals(r), "C: repeated search gives the same route");
    }

    // Hint dari posisi saat ini (GameState.route)
    static void hintRoute() {
        Maze m = new Maze("S#E", "...");
        GameState g = new GameState(m, new BfsFinder());

        List<Cell> first = g.route();
        require(first.get(0).equals(m.start()) && first.get(1).equals(new Cell(1, 0)), "route: hint from (0,0) points down");
        g.route();
        g.route();
        require(g.player().equals(m.start()) && g.moves() == 0, "route: repeated hints preserve position and count");

        require(g.move(1, 0) && g.move(0, 1), "route: walk to (1,1)");
        List<Cell> fromMid = g.route();
        require(fromMid.get(0).equals(new Cell(1, 1)), "route: starts at the CURRENT position");
        require(fromMid.get(1).equals(new Cell(1, 2)), "route: hint from (1,1) points right");
        require(validRoute(m, fromMid, new Cell(1, 1), m.exit(), 2), "route: two moves left from (1,1)");
        require(g.player().equals(new Cell(1, 1)) && g.moves() == 2, "route: asking for a hint changes nothing");

        // Pemain sudah di exit -> rute satu sel
        require(g.move(0, 1) && g.move(-1, 0) && g.won(), "route: reach the exit");
        require(g.route().equals(List.of(m.exit())), "route: at the exit the route is a singleton");

        // Exit tidak terjangkau dari GameState
        GameState blocked = new GameState(new Maze("S#E"), new BfsFinder());
        require(blocked.route().isEmpty(), "route: unreachable exit gives an empty route");

        // Menjauh dari pintu masuk di DEMO lalu minta hint lagi: kotak berikutnya bersebelahan
        GameState demo = new GameState(MazeApp.DEMO, new BfsFinder());
        require(demo.move(0, 1) && demo.move(0, 1), "route: DEMO walk right twice");
        List<Cell> dr = demo.route();
        require(MazeApp.DEMO.neighbours(demo.player()).contains(dr.get(1)), "route: next hint square is adjacent");
        require(validRoute(MazeApp.DEMO, dr, demo.player(), MazeApp.DEMO.exit(), dr.size() - 1), "route: DEMO route is legal");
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