# Design Note: Garden Maze Escape

Kelompok **Penggemar Aspen**: Dimas Dwi Darmawan (5026251058), Mohammad Daffa Balthazar Rusbini (5026251106),
Fadhil Mauludi (5026251221).

- Repository: https://github.com/dimasdwidarmawan/ES234317-DSA-26-FinalProject_Penggemar-Aspen
- Build, run, test: lihat `README.md` (`javac --release 17 -d out "@sources.txt"`, `java -cp out maze.Checks milestones`,
  `java -cp out maze.MazeApp`).

---

## Halaman 1

### UML final

```mermaid
classDiagram
    class MazeApp {
        <<JFrame>>
        -gameState : GameState
        -mazePanel : GardenMazePanel
        -sounds : SoundEffects
        -mazeGenerator : MazeGenerator
        -restartGame() void
        -nextMap() void
    }
    class GardenMazePanel {
        <<JPanel, inner class>>
        -state : GameState
        -hint : HintTracker
        +requestHint() void
        -processPlayerInput(dr, dc) void
    }
    class GameState {
        -player : Cell
        -moves : int
        +move(dr, dc) boolean
        +reset() void
        +route() List~Cell~
        +won() boolean
    }
    class Maze {
        -rows : List~String~
        +open(p) boolean
        +neighbours(p) List~Cell~
        +start() Cell
        +exit() Cell
    }
    class Cell {
        <<record>>
        +row() int
        +col() int
        +offset(dr, dc) Cell
    }
    class PathFinder {
        <<interface>>
        +path(maze, from, to) List~Cell~
    }
    class BfsFinder {
        +path(maze, from, to) List~Cell~
    }
    class HintTracker {
        -status : Status
        -target : Cell
        +request(game) Status
        +afterMove(moved) void
        +clear() void
    }
    class MazeGenerator {
        +generate(width, height) String[]
    }
    class SoundEffects

    MazeApp *-- GardenMazePanel
    MazeApp --> GameState
    MazeApp --> SoundEffects
    MazeApp --> MazeGenerator
    GardenMazePanel --> GameState
    GardenMazePanel *-- HintTracker
    GameState --> Maze
    GameState --> PathFinder
    BfsFinder ..|> PathFinder
    BfsFinder ..> Maze : traverses
    HintTracker ..> GameState : route()
    MazeGenerator ..> BfsFinder : validates
    Maze --> Cell : start, exit
```

Perbedaan dari UML starter: `MazeApp` sekarang `JFrame`, dan papan digambar oleh inner class `GardenMazePanel`.
Status hint dipindah ke `HintTracker` agar bisa diuji tanpa Swing. `MazeGenerator` dan `SoundEffects` adalah
tambahan untuk fitur.

### Trace BFS

Peta `S#E / ...`, urutan arah atas, bawah, kiri, kanan. Sel ditandai *discovered* saat pertama kali masuk antrean,
dan parent dicatat saat itu juga.

| Dikeluarkan | Tetangga yang diperiksa | Antrean setelah ekspansi | Parent dicatat |
|---|---|---|---|
| (0,0) | (1,0) | [(1,0)] | (1,0) dari (0,0) |
| (1,0) | (0,0) sudah, (1,1) | [(1,1)] | (1,1) dari (1,0) |
| (1,1) | (1,0) sudah, (1,2) | [(1,2)] | (1,2) dari (1,1) |
| (1,2) | (0,2), (1,1) sudah | [(0,2)] | (0,2) dari (1,2) |
| (0,2) | exit dikeluarkan, berhenti | | |

Rekonstruksi: ikuti parent dari exit, (0,2) ← (1,2) ← (1,1) ← (1,0) ← (0,0), lalu dibalik menjadi
(0,0), (1,0), (1,1), (1,2), (0,2). Panjang 4 langkah, dan hint dari (0,0) menunjuk ke bawah.

---

## Halaman 2

### Tie-break

Peta terbuka `S. / .E` punya dua rute terpendek dengan panjang 2.

| Urutan arah | Antrean setelah (0,0) | Exit ditemukan dari | Hint pertama | Panjang |
|---|---|---|---|---|
| atas, bawah, kiri, kanan (dipakai) | [(1,0), (0,1)] | (1,0) | bawah | 2 |
| kanan, bawah, kiri, atas | [(0,1), (1,0)] | (0,1) | kanan | 2 |

Semua sisi berbobot sama dan BFS memproses antrean FIFO lapis demi lapis (jarak 0, lalu 1, lalu 2), jadi sel
pertama kali ditemukan selalu pada jarak minimum. Tetangga yang ditemukan lebih dulu menjadi parent exit, sehingga
urutan arah menentukan hint mana yang menang ketika panjangnya sama. Kedua hint sama-sama benar. Setiap sel
punya tepat satu parent yang dicatat sekali, sehingga link parent membentuk pohon atas sel yang sudah ditemukan.
Kalau parent ditimpa, atau sel baru ditandai saat dikeluarkan, sel yang sama bisa masuk antrean dua kali dan rute
bisa bukan yang terpendek.

### Kompleksitas

Misalkan V = jumlah sel terbuka dan E = jumlah sisi legal (tak berarah). Setiap sel masuk dan keluar antrean paling
banyak sekali karena ditandai saat ditemukan. Saat dikeluarkan, keempat arahnya diperiksa, sehingga setiap sisi
diperiksa dua kali (sekali dari tiap ujung). Total waktu O(V + E). Di grid setiap sel punya paling banyak 4
tetangga, jadi E ≤ 2V dan waktunya juga O(V).

Memori tambahan per pencarian: `HashMap<Cell, Cell>` untuk parent (sekaligus catatan discovered) berisi paling
banyak V entri, `ArrayDeque` paling banyak V sel, dan list rute paling banyak V sel. Totalnya O(V). Tidak ada array
yang dialokasikan untuk sel dinding, karena peta disimpan sebagai `List<String>` di `Maze` dan hanya sel terbuka yang
masuk ke map.

### Hasil tes

`java -cp out maze.Checks milestones` → **All 187 checks passed**.

| Grup | Yang dicek |
|---|---|
| A | Tetangga di pojok, dinding, lorong, persimpangan; urutan arah tetap; setiap sisi dua arah |
| B | Dinding, batas, diagonal dan lompat dua kotak ditolak; menang dalam satu langkah; langkah setelah menang diabaikan; restart |
| C | `S#E/...` memutar 4 langkah; `S./.E` 2 langkah dan tetap berhenti walaupun ada loop; `S#E` rute kosong; titik awal = tujuan memberi rute satu sel |
| route | Hint dari (0,0) ke bawah dan dari (1,1) ke kanan; hint berulang tidak mengubah posisi dan langkah; rute selalu dari posisi saat ini |
| D | Siklus penanda: muncul saat diminta, tetap setelah langkah ditolak, hilang setelah langkah berhasil dan restart; exit tak terjangkau; pemain di exit |
| F | 200 peta acak: ukuran, start di pojok kiri atas, pinggir tertutup, selalu ada rute sah, "Sisa ke finish" sama dengan panjang rute BFS |

Checks juga diuji dengan kesalahan yang disengaja: mengganti antrean BFS menjadi LIFO membuat grup C gagal, dan
tidak menghapus penanda setelah melangkah membuat grup D gagal.

### Fitur dan playtest

- **Pemain dan kesulitannya:** fitur utama adalah Game Over saat menabrak semak beserta kartu hasil "Sisa ke
  finish", didukung tombol Hint. Pemainnya adalah pemain baru yang belum hafal peta: setelah salah langkah ia tidak
  tahu seberapa jauh lagi ke finish dan ke arah mana harus berjalan.
- **Kondisi lulus (ditulis sebelum implementasi):** (1) setelah menabrak semak, kartu hasil menampilkan jumlah
  langkah dan "Sisa ke finish" yang sama dengan panjang rute BFS dari posisi terakhir; (2) pemain bisa langsung main
  lagi dengan Enter, Spasi, R, atau tombol Main Lagi; (3) Hint menandai tepat satu kotak berikutnya tanpa mengubah
  posisi dan jumlah langkah; (4) setiap peta dari "Ganti Taman" selalu punya rute sah dari start ke finish.
  Kondisi (1) dan (4) diuji otomatis di grup F, kondisi (3) di grup route dan D.
- **Keputusan desain yang perlu dijelaskan:** menabrak semak langsung Game Over walaupun `GameState.move` tetap
  menolak langkah tanpa mengubah state; peta acak hanya muncul lewat "Ganti Taman", peta pertama tetap.

### Kontribusi anggota

| Anggota | Kontribusi |
|---|---|
| Dimas Dwi Darmawan | Pemilik repo utama dan me-merge pull request anggota; TODO A `Maze.neighbours` (urutan arah tetap, filter lewat `open()`); "Upgrade UI/UX" tampilan papan dan jendela di `MazeApp`; `.gitignore` dan menghapus file hasil compile (`bin/`, `out/`) dari repo; Checks siklus hint (grup D) dan 200 peta acak (grup F) |
| Mohammad Daffa Balthazar Rusbini | Checks milestone A dan B sesuai kasus Guide; Checks milestone C (BFS) dan rute dari posisi saat ini sesuai tabel Guide langkah 12; efek suara dan musik tema (`SoundEffects`, folder `sfx/`); tombol dan keyboard H, R, N dengan `Action` bersama; identitas kelompok di setiap file Java |
| Fadhil Mauludi | TODO B `GameState.move` (satu langkah ortogonal legal, dihitung sekali, berhenti setelah menang); implementasi BFS di `BfsFinder`; animasi jatuh dan Game Over saat menabrak semak beserta kartu hasil; `MazeGenerator` untuk "Ganti Taman" dan perbaikan suara; `HintTracker` (penanda kotak berikutnya, hilang setelah langkah berhasil, pesan exit tak terjangkau); README dan design note |

Penggunaan alat bantu: asisten AI (Claude) dipakai untuk membantu menyusun draf kode, Checks, README, dan design
note. Semua hasilnya dibaca, dijalankan, diuji dengan `maze.Checks milestones`, dan disesuaikan oleh anggota
kelompok sebelum di-commit dari akun masing-masing.
