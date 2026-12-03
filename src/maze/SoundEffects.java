package maze;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

final class SoundEffects implements AutoCloseable {
    private final Clip theme = load("A Home for Flowers (Tulip).wav");
    private final Clip result = load("omori-win.wav");
    private final Clip damage = load("snd_damage.wav");
    private final Clip victory = load("SE_Picnic.wav");
    private final Clip move = load("SYS_move.wav");

    void beginGame() {
        stop(result);
        stop(damage);
        stop(victory);
        loop(theme);
    }

    void playMove() {
        play(move);
    }

    void lose() {
        stop(theme);
        stop(victory);
        play(damage);
    }

    void startResultLoop() {
        loop(result);
    }

    void win() {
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
        if (clip != null && clip.isRunning()) {
            clip.stop();
        }
    }

    private static Clip load(String filename) {
        URL resource = SoundEffects.class.getResource("/sfx/" + filename);
        Clip clip = null;
        try (AudioInputStream audio = resource != null
                ? AudioSystem.getAudioInputStream(resource)
                : AudioSystem.getAudioInputStream(Path.of("sfx", filename).toFile())) {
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

    @Override
    public void close() {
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
