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
 * Menyimpan status penanda hint, terpisah dari Swing supaya bisa diuji di
 * Checks.
 *
 * Aturan (Guide langkah 09 dan 12):
 * - request() meminta GameState.route() dari posisi SAAT INI dan menandai index
 * 1
 * (kotak berikutnya). Posisi pemain dan jumlah langkah tidak berubah.
 * - Rute kosong berarti exit tidak terjangkau; rute berisi satu sel berarti
 * pemain
 * sudah berada di exit.
 * - Langkah yang berhasil dan restart menghapus penanda lama.
 */
final class HintTracker {
    enum Status {
        HIDDEN, NEXT_STEP, UNREACHABLE, AT_EXIT
    }

    private Status status = Status.HIDDEN;
    private Cell target;
    private String direction = "";
    private int remainingMoves = -1;

    Status request(GameState game) {
        List<Cell> route = game.route();
        if (route.isEmpty()) {
            set(Status.UNREACHABLE, null, "", -1);
        } else if (route.size() == 1) {
            set(Status.AT_EXIT, null, "", 0);
        } else {
            Cell next = route.get(1);
            set(Status.NEXT_STEP, next, directionName(game.player(), next), route.size() - 1);
        }
        return status;
    }

    /**
     * Dipanggil setelah setiap input gerak. Hanya langkah yang berhasil menghapus
     * penanda.
     */
    void afterMove(boolean moved) {
        if (moved)
            clear();
    }

    void clear() {
        set(Status.HIDDEN, null, "", -1);
    }

    Status status() {
        return status;
    }

    /** Kotak berikutnya pada rute terpendek, atau null jika tidak ada penanda. */
    Cell target() {
        return target;
    }

    /** "atas", "bawah", "kiri" atau "kanan"; kosong jika tidak ada penanda. */
    String direction() {
        return direction;
    }

    /**
     * Panjang rute terpendek (dalam langkah) saat hint diminta; -1 jika tidak ada.
     */
    int remainingMoves() {
        return remainingMoves;
    }

    String message() {
        switch (status) {
            case NEXT_STEP:
                return "Hint: langkah berikutnya ke " + direction.toUpperCase()
                        + " (sisa " + remainingMoves + " langkah ke finish).";
            case UNREACHABLE:
                return "Hint: exit tidak bisa dijangkau dari posisi ini.";
            case AT_EXIT:
                return "Hint: kamu sudah berada di finish.";
            default:
                return "";
        }
    }

    static String directionName(Cell from, Cell to) {
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        if (dr == -1 && dc == 0)
            return "atas";
        if (dr == 1 && dc == 0)
            return "bawah";
        if (dr == 0 && dc == -1)
            return "kiri";
        if (dr == 0 && dc == 1)
            return "kanan";
        throw new IllegalArgumentException("Not an orthogonal step: " + from + " -> " + to);
    }

    private void set(Status s, Cell t, String dir, int remaining) {
        status = s;
        target = t;
        direction = dir;
        remainingMoves = remaining;
    }
}