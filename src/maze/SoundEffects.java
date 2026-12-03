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

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

final class SoundEffects implements AutoCloseable {
    // Dimuat di thread latar belakang agar jendela game tidak macet saat dibuka
    // (file tema ~16 MB). Selama belum selesai dimuat, clip bernilai null dan diabaikan.
    private volatile Clip theme;
    private volatile Clip result;
    private volatile Clip damage;
    private volatile Clip victory;
    private volatile Clip move;
    private volatile boolean themeWanted = false;
    private volatile boolean closed = false;

    SoundEffects() {
        Thread loader = new Thread(() -> {
            // efek pendek dulu supaya langsung terdengar, musik besar belakangan
            move = load("SYS_move.wav");
            damage = load("snd_damage.wav");
            victory = load("SE_Picnic.wav");
            result = load("omori-win.wav");
            theme = load("A Home for Flowers (Tulip).wav");
            synchronized (this) {
                if (closed) {
                    close();
                } else if (themeWanted) {
                    loop(theme); // beginGame() dipanggil sebelum tema selesai dimuat
                }
            }
        }, "sound-loader");
        loader.setDaemon(true);
        loader.start();
    }

    synchronized void beginGame() {
        stop(result);
        stop(damage);
        stop(victory);
        themeWanted = true;
        loop(theme);
    }

    void playMove() {
        play(move);
    }

    synchronized void lose() {
        themeWanted = false;
        stop(theme);
        stop(victory);
        play(damage);
    }

    synchronized void startResultLoop() {
        loop(result);
    }

    synchronized void win() {
        themeWanted = false;
        stop(theme);
        stop(damage);
        play(victory);
    }

    private static void play(Clip clip) {
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        }
    }

    private static void loop(Clip clip) {
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    private static void stop(Clip clip) {
        // Tanpa cek isRunning(): clip yang baru saja start() belum tentu "running",
        // sehingga suara bisa lolos tidak terhenti saat pemain cepat menekan Ulangi.
        if (clip != null) {
            clip.stop();
        }
    }

    private static Clip load(String filename) {
        URL resource = SoundEffects.class.getResource("/sfx/" + filename);
        File file = resource == null ? findFile(filename) : null;
        if (resource == null && file == null) {
            System.err.println("Unable to find sound sfx/" + filename);
            return null;
        }
        Clip clip = null;
        try (AudioInputStream audio = resource != null
                ? AudioSystem.getAudioInputStream(resource)
                : AudioSystem.getAudioInputStream(file)) {
            clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException | IllegalArgumentException e) {
            if (clip != null) {
                clip.close();
            }
            System.err.println("Unable to load sound sfx/" + filename + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Cari folder sfx/ di folder kerja saat ini, lalu naik dari lokasi file .class
     * (misalnya out/ atau bin/ -> root proyek). Dengan begitu suara tetap jalan
     * walaupun game dijalankan dari IDE atau dari folder lain.
     */
    private static File findFile(String filename) {
        Path direct = Path.of("sfx", filename);
        if (Files.isRegularFile(direct)) return direct.toFile();
        try {
            Path dir = Path.of(SoundEffects.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            for (int i = 0; i < 4 && dir != null; i++, dir = dir.getParent()) {
                Path candidate = dir.resolve("sfx").resolve(filename);
                if (Files.isRegularFile(candidate)) return candidate.toFile();
            }
        } catch (Exception ignored) {
            // lokasi kode tidak diketahui; cukup pakai folder kerja
        }
        return null;
    }

    @Override
    public synchronized void close() {
        closed = true;
        close(theme);
        close(result);
        close(damage);
        close(victory);
        close(move);
    }

    private static void close(Clip clip) {
        if (clip != null) {
            clip.close();
        }
    }
}
