public final class HeartbeatSFX {

    private static final double INNER_RADIUS = 1.5 * TileMap.TILE_SIZE;
    private static final long SLOW_BEAT_DELAY_NANOS = 1_200_000_000L;
    private static final long FAST_BEAT_DELAY_NANOS = 380_000_000L;

    private final SoundEffect beat;
    private boolean active;
    private long lastBeatAtNanos;

    public HeartbeatSFX(String audioPath) {
        beat = new SoundEffect(audioPath);
    }

    public synchronized void update(Caretaker caretaker, Player player,
                                    boolean inSameRoom) {
        if (caretaker == null || player == null || !inSameRoom
                || !caretaker.isWithinDetectionRange(player)) {
            stop();
            return;
        }

        double dx = caretaker.getX() + caretaker.getWidth() / 2.0
                - (player.getX() + player.getWidth() / 2.0);
        double dy = caretaker.getY() + caretaker.getHeight() / 2.0
                - (player.getY() + player.getHeight() / 2.0);
        double distance = Math.hypot(dx, dy);
        long now = System.nanoTime();
        long beatDelay = getBeatDelay(distance, caretaker.isChasingPlayer());
        if (!active) {
            active = true;
            lastBeatAtNanos = 0;
        }
        if (!beat.isPlaying()
                && (lastBeatAtNanos == 0 || now - lastBeatAtNanos >= beatDelay)) {
            beat.playOnce();
            lastBeatAtNanos = now;
        }
    }

    private long getBeatDelay(double distance, boolean chasing) {
        if (chasing || distance <= INNER_RADIUS) {
            return FAST_BEAT_DELAY_NANOS;
        }
        double detectionRadius = 4.0 * TileMap.TILE_SIZE;
        double progress = (detectionRadius - distance)
                / (detectionRadius - INNER_RADIUS);
        return Math.round(SLOW_BEAT_DELAY_NANOS
                - progress * (SLOW_BEAT_DELAY_NANOS - FAST_BEAT_DELAY_NANOS));
    }

    public synchronized void stop() {
        active = false;
        lastBeatAtNanos = 0;
        beat.stop();
    }

    public synchronized void close() {
        stop();
        beat.close();
    }
}
