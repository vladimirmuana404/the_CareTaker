import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.player.Player;

public final class SoundEffect {

    private final Path track;
    private byte[] audioData;
    private boolean loadComplete;
    private boolean closed;
    private boolean requested;
    private boolean looping;
    private long generation;
    private Player activePlayer;

    public SoundEffect(String track) {
        this.track = Paths.get(track);
        Thread worker = new Thread(this::playbackLoop, "sfx-" + this.track.getFileName());
        worker.setDaemon(true);
        worker.start();
    }

    public synchronized void playOnce() {
        start(false);
    }

    public synchronized boolean isPlaying() {
        return requested;
    }

    public synchronized void startLoop() {
        if (requested && looping) {
            return;
        }
        start(true);
    }

    public synchronized void stop() {
        requested = false;
        looping = false;
        generation++;
        if (activePlayer != null) {
            activePlayer.close();
            activePlayer = null;
        }
        notifyAll();
    }

    public synchronized void close() {
        stop();
        closed = true;
        notifyAll();
    }

    private synchronized void start(boolean repeat) {
        if (closed) {
            return;
        }
        if (activePlayer != null) {
            activePlayer.close();
            activePlayer = null;
        }
        requested = true;
        looping = repeat;
        generation++;
        notifyAll();
    }

    private void playbackLoop() {
        try {
            audioData = Files.readAllBytes(track);
        } catch (IOException e) {
            System.err.println("Unable to load sound effect " + track + ": " + e.getMessage());
        }
        synchronized (this) {
            loadComplete = true;
            notifyAll();
        }

        while (true) {
            byte[] data;
            long playbackGeneration;
            synchronized (this) {
                while (!closed && (!loadComplete || !requested)) {
                    try {
                        wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                if (closed) {
                    return;
                }
                if (audioData == null) {
                    requested = false;
                    continue;
                }
                data = audioData;
                playbackGeneration = generation;
            }

            Player player = null;
            try {
                player = new Player(new ByteArrayInputStream(data));
                synchronized (this) {
                    if (closed || !requested || generation != playbackGeneration) {
                        player.close();
                        continue;
                    }
                    activePlayer = player;
                }
                player.play();
            } catch (JavaLayerException e) {
                boolean reportError;
                synchronized (this) {
                    reportError = requested && generation == playbackGeneration;
                    if (reportError) {
                        requested = false;
                        looping = false;
                        activePlayer = null;
                    }
                }
                if (reportError) {
                    System.err.println("Unable to play sound effect " + track + ": "
                            + e.getMessage());
                }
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

            synchronized (this) {
                if (requested && generation == playbackGeneration && !looping) {
                    requested = false;
                }
            }
        }
    }
}
