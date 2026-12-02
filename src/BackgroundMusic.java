import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.player.Player;

public final class BackgroundMusic {

    private final Path track;
    private final String threadName;

    private boolean requested;
    private long generation;
    private Player activePlayer;

    public BackgroundMusic(String track, String threadName) {
        this.track = Paths.get(track);
        this.threadName = threadName;
    }

    public synchronized void start() {
        if (requested) {
            return;
        }
        requested = true;
        long playbackGeneration = ++generation;
        Thread worker = new Thread(() -> playLoop(playbackGeneration), threadName);
        worker.setDaemon(true);
        worker.start();
    }

    public synchronized void stop() {
        requested = false;
        generation++;
        if (activePlayer != null) {
            activePlayer.close();
            activePlayer = null;
        }
    }

    private void playLoop(long playbackGeneration) {
        while (isRequested(playbackGeneration)) {
            Player player = null;
            try (BufferedInputStream stream =
                    new BufferedInputStream(Files.newInputStream(track))) {
                player = new Player(stream);
                synchronized (this) {
                    if (!requested || generation != playbackGeneration) {
                        player.close();
                        return;
                    }
                    activePlayer = player;
                }
                player.play();
            } catch (IOException | JavaLayerException e) {
                boolean reportError;
                synchronized (this) {
                    reportError = requested && generation == playbackGeneration;
                    if (reportError) {
                        requested = false;
                        activePlayer = null;
                    }
                }
                if (reportError) {
                    System.err.println("Unable to play music " + track + ": "
                            + e.getMessage());
                }
                return;
            } finally {
                if (player != null) {
                    synchronized (this) {
                        if (activePlayer == player) {
                            activePlayer = null;
                        }
                    }
                    player.close();
                }
            }
        }
    }

    private synchronized boolean isRequested(long playbackGeneration) {
        return requested && generation == playbackGeneration;
    }
}
