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

/** Zero-based coordinates. Records provide value equality for sets and maps. */
public record Cell(int row, int col) {
    public Cell offset(int dr, int dc) { return new Cell(row + dr, col + dc); }
}
