# Garden Maze Escape · ES234317 Algorithm and Data Structures

Group Capstone Project, kelompok **Penggemar Aspen**:

| No | NRP | Nama |
|---|---|---|
| 1 | 5026251058 | Dimas Dwi Darmawan |
| 2 | 5026251106 | Mohammad Daffa Balthazar Rusbini |
| 3 | 5026251221 | Fadhil Mauludi |

Game desktop Java Swing: bawa si laki-laki melewati labirin semak menuju si perempuan di garis finish.
Tombol **Hint** memakai breadth-first search (BFS) untuk menandai kotak berikutnya pada rute terpendek
dari posisi pemain saat ini. Spesifikasi tugas: `ES234317___Algorithms_and_Data_Structures___L26_FP_Specification.pdf`
dan `docs/Maze_Escape_Guide.pdf`. Design note: [`docs/design-note.md`](docs/design-note.md).

## Build, run, test

Butuh JDK 17 atau lebih baru dan desktop grafis. Jalankan dari folder yang berisi `sources.txt`:

```
javac --release 17 -d out "@sources.txt"
java -cp out maze.Checks milestones
java -cp out maze.MazeApp
```

Hasil yang diharapkan dari `maze.Checks milestones`:

```
Supplied model checks passed.
A  Maze.neighbours        passed
B  GameState.move         passed
C  BfsFinder.path         passed
   GameState.route        passed
D  Hint lifecycle         passed
F  Random garden maps     passed
All 187 checks passed.
```

Uji manual "exit tidak terjangkau" (fixture `S#E` dari Guide langkah 12):

```
java -cp out maze.MazeApp unreachable
```

Tekan **H**: status bar menampilkan "exit tidak bisa dijangkau". Tanpa argumen, game kembali memakai peta taman biasa.

Di IDE: tandai `src` dan `test` sebagai source root, lalu jalankan `maze.MazeApp`. File Java baru harus
ditambahkan ke `sources.txt`. Folder `out/` dan `bin/` tidak di-commit (lihat `.gitignore`).

## Kontrol

| Aksi | Keyboard | Tombol |
|---|---|---|
| Jalan | W A S D / panah | |
| Hint (tandai kotak berikutnya) | H | Hint (H) |
| Ulangi dari awal | R | Ulangi (R) |
| Ganti taman (peta acak) | N | Ganti Taman (N) |
| Main lagi di layar hasil | Enter / Spasi / R | Main Lagi |

Tombol dan keyboard memakai objek `Action` yang sama (Swing Key Bindings), jadi hasilnya selalu sama.

## Aturan dan fitur

- Satu langkah ke kotak terbuka di atas, bawah, kiri atau kanan menambah 1 langkah. Dinding, batas peta,
  langkah diagonal dan langkah setelah menang ditolak oleh `GameState.move` dan tidak mengubah state.
- **Hint**: `GameState.route()` meminta `BfsFinder` mencari rute dari posisi saat ini. Kotak berikutnya
  (index 1) disorot dengan panah, dan status bar menyebut arah serta sisa langkah. Posisi dan jumlah langkah
  tidak berubah. Langkah yang berhasil dan restart menghapus penanda. Jika rute kosong, game melaporkan
  exit tidak terjangkau; jika pemain sudah di finish, game mengatakannya.
- **Game Over saat menabrak semak**: animasi jatuh, lalu kartu hasil berisi jumlah langkah dan
  "Sisa ke finish" (panjang rute BFS dari posisi terakhir). `GameState` tetap tidak berubah; Game Over
  adalah aturan di lapisan tampilan.
- **Ganti Taman**: `MazeGenerator` membuat peta acak 15x13 atau 17x13 (DFS acak + beberapa jalur
  alternatif). Finish diletakkan di sel terjauh dari start, dan setiap peta dicek dengan `BfsFinder`
  sehingga selalu ada jalan. Peta pertama saat game dibuka selalu peta taman yang tetap.
- **Suara**: file WAV di `sfx/` untuk langkah, tabrakan, kemenangan, serta musik tema dan musik hasil.
  File dimuat di thread latar belakang dan dicari juga dari lokasi file `.class`, jadi tetap terdengar
  walaupun game dijalankan dari IDE.

## Struktur kode

| File | Tanggung jawab |
|---|---|
| `Cell` | Koordinat (baris, kolom) berbasis nol, record dengan value equality |
| `Maze` | Peta, `open`, `neighbours` (urutan tetap: atas, bawah, kiri, kanan) |
| `GameState` | Posisi pemain, jumlah langkah, `move`, `reset`, `route` |
| `PathFinder` / `BfsFinder` | Kontrak pencarian rute dan implementasi BFS |
| `HintTracker` | Status penanda hint, dapat diuji tanpa Swing |
| `MazeGenerator` | Peta acak yang selalu bisa diselesaikan |
| `SoundEffects` | Musik dan efek suara |
| `MazeApp` | Jendela Swing, kontrol, gambar papan dan animasi |
| `test/maze/Checks` | Checks yang bisa diulang tanpa membuka jendela |