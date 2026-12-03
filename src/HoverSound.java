import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

public final class HoverSound {

    private final Path track;

    private Clip clip;
    private boolean playWhenReady;
    private boolean closed;

    public HoverSound() {
        this("assets/sounds/cursor_bgm.wav");
    }

    public HoverSound(String track) {
        this.track = Paths.get(track);
        Thread loader = new Thread(this::loadClip, "menu-hover-sound-loader");
        loader.setDaemon(true);
        loader.start();
    }

    public synchronized void play() {
        if (closed) {
            return;
        }
        if (clip == null) {
            playWhenReady = true;
            return;
        }
        playClip();
    }

    public synchronized void stop() {
        playWhenReady = false;
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);
        }
    }

    public synchronized void close() {
        stop();
        closed = true;
        if (clip != null) {
            clip.close();
            clip = null;
        }
    }

    private void loadClip() {
        Clip loadedClip = null;
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(track.toFile())) {
            loadedClip = AudioSystem.getClip();
            loadedClip.open(stream);
            synchronized (this) {
                if (closed) {
                    return;
                }
                clip = loadedClip;
                loadedClip = null;
                if (playWhenReady) {
                    playWhenReady = false;
                    playClip();
                }
            }
        } catch (IOException | LineUnavailableException | UnsupportedAudioFileException e) {
            System.err.println("Unable to load menu sound " + track + ": "
                    + e.getMessage());
        } finally {
            if (loadedClip != null) {
                loadedClip.close();
            }
        }
    }

    private void playClip() {
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }
}
