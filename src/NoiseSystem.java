import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.EnumMap;

public final class NoiseSystem {

    public enum Type {
        KEY_DROP("assets/sounds/key_drop.wav", 220, 2_000_000_000L),
        RUNNING_FOOTSTEP("assets/sounds/running_footstep.wav", 180, 900_000_000L),
        DOOR_UNLOCK("assets/sounds/door_unlock.wav", 300, 3_000_000_000L);

        private final String soundPath;
        private final int hearingRadius;
        private final long durationNanos;

        Type(String soundPath, int hearingRadius, long durationNanos) {
            this.soundPath = soundPath;
            this.hearingRadius = hearingRadius;
            this.durationNanos = durationNanos;
        }
    }

    private static final class NoiseEvent {
        private final Type type;
        private final String room;
        private final int x;
        private final int y;
        private final long emittedAtNanos;

        private NoiseEvent(Type type, String room, int x, int y, long emittedAtNanos) {
            this.type = type;
            this.room = room;
            this.x = x;
            this.y = y;
            this.emittedAtNanos = emittedAtNanos;
        }
    }

    private final ArrayList<NoiseEvent> events = new ArrayList<NoiseEvent>();
    private final EnumMap<Type, HoverSound> sounds = new EnumMap<Type, HoverSound>(Type.class);

    public NoiseSystem() {
        for (Type type : Type.values()) {
            if (Files.isRegularFile(Paths.get(type.soundPath))) {
                sounds.put(type, new HoverSound(type.soundPath));
            }
        }
    }

    public void emit(Type type, String room, int x, int y) {
        if (type == null || room == null || room.isEmpty()) {
            throw new IllegalArgumentException("A noise type and room are required.");
        }

        long now = System.nanoTime();
        events.add(new NoiseEvent(type, room, x, y, now));
        HoverSound sound = sounds.get(type);
        if (sound != null) {
            sound.play();
        }
        removeExpiredEvents(now);
    }

    public boolean canHear(String room, int x, int y, long now) {
        removeExpiredEvents(now);
        for (NoiseEvent event : events) {
            if (event.room.equals(room)
                    && Math.hypot(event.x - x, event.y - y) <= event.type.hearingRadius) {
                return true;
            }
        }
        return false;
    }

    public void clearEvents() {
        events.clear();
    }

    public void close() {
        for (HoverSound sound : sounds.values()) {
            sound.close();
        }
        sounds.clear();
        events.clear();
    }

    private void removeExpiredEvents(long now) {
        for (int i = events.size() - 1; i >= 0; i--) {
            NoiseEvent event = events.get(i);
            if (now - event.emittedAtNanos >= event.type.durationNanos) {
                events.remove(i);
            }
        }
    }
}
