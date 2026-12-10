import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

// OOP - INHERITANCE: Caretaker IS-A GameObject.
public class Caretaker extends GameObject {

    public static final int STUN_DURATION_SECONDS = 15;
    private static final int CHASE_SPEED = 1;
    private static final int SPRITE_HEIGHT = GameObject.CHARACTER_SIZE * 3 / 2;
    private static final int WALK_FRAME_DELAY = 7;
    private static final int RUN_FRAME_DELAY = 4;
    private static final int SEARCH_FRAME_DELAY = 8;
    private static final int STUN_FRAME_DELAY = 12;
    private static final double DETECTION_RADIUS = 4.0 * TileMap.TILE_SIZE;
    private static final double WARNING_RADIUS = 5.5 * TileMap.TILE_SIZE;
    private static final double LOST_SIGHT_RADIUS = 6.0 * TileMap.TILE_SIZE;
    private static final long INVESTIGATION_SEARCH_NANOS = 2_500_000_000L;

    private enum Animation {
        IDLE, WALKING, RUNNING, SEARCHING, STUNNED
    }

    private static final String[] DIRECTIONS = { "up", "down", "left", "right" };
    private static final String[] WALKING_DIRECTIONS = { "back", "front", "left", "right" };

    private long stunnedUntilNanos;
    private Player target;
    private int targetX;
    private int targetY;
    private boolean hasPositionTarget;
    private boolean roaming;
    private boolean investigating;
    private long investigationSearchStartedAtNanos;
    private boolean playerWasConcealed;
    private boolean playerDetectedEvent;
    private boolean playerHidEvent;
    private boolean investigationSearchStartedEvent;
    private int lastKnownPlayerX;
    private int lastKnownPlayerY;
    private boolean hasLastKnownPlayerPosition;
    private TileMap map;
    private ArrayList<Furniture> furniture;
    private ArrayList<Door> doors;
    private final HashMap<TileMap, HashMap<Long, Integer>> rememberedPlayerTiles =
            new HashMap<TileMap, HashMap<Long, Integer>>();
    private final Random random = new Random();
    private long nextRoamTargetAtNanos;
    private final Image idleImage;
    private final Image[][] walkingFrames;
    private final Image[][] runningFrames;
    private final Image[] searchingFrames;
    private final Image[] fallFrames;
    private final Image[] downedFrames;
    private Animation animation = Animation.IDLE;
    private int facing = Player.DOWN;
    private int animationFrame;
    private int animationTimer;
    private ArrayList<int[]> route = new ArrayList<int[]>();
    private int routeRecomputeDelay;

    public Caretaker(int col, int row) {
        super(col * TileMap.TILE_SIZE + 10, row * TileMap.TILE_SIZE + 12, 28, 24);
        setCharacterSprite();                // same idea as the player
        setSpriteBox(GameObject.CHARACTER_SIZE, SPRITE_HEIGHT,
                -(GameObject.CHARACTER_SIZE - getWidth()) / 2,
                getHeight() - SPRITE_HEIGHT * 15 / 16);
        idleImage = AssetLoader.load("images/caretaker/walking/idle.png");
        walkingFrames = loadWalkingFrames("images/caretaker/walking");
        runningFrames = loadDirectionalFrames("images/caretaker/running");
        searchingFrames = loadFrames("images/caretaker/searching", "search");
        fallFrames = loadNamedFrames("images/caretaker/stunned/caretaker_revised_fall_and_downed_poses",
                "fall", 3);
        downedFrames = loadNamedFrames("images/caretaker/stunned/caretaker_revised_fall_and_downed_poses",
                "downed", 4);
        setSprite(idleImage);
    }

    // OOP - POLYMORPHISM:
    public void update() {
        if (isStunned() || (target == null && !hasPositionTarget) || map == null) {
            updateAnimation(Animation.STUNNED, facing);
            return;
        }

        if (investigating && isAtPositionTarget()) {
            long now = System.nanoTime();
            if (investigationSearchStartedAtNanos == 0) {
                investigationSearchStartedAtNanos = now;
                investigationSearchStartedEvent = true;
            }
            if (now - investigationSearchStartedAtNanos >= INVESTIGATION_SEARCH_NANOS) {
                investigating = false;
                hasPositionTarget = false;
                investigationSearchStartedAtNanos = 0;
                updateAnimation(Animation.IDLE, facing);
            } else {
                updateAnimation(Animation.SEARCHING, facing);
            }
            return;
        }

        int targetCenterX = target == null
                ? targetX : target.getX() + target.getWidth() / 2;
        int targetCenterY = target == null
                ? targetY : target.getY() + target.getHeight() / 2;
        if (route.isEmpty() || routeRecomputeDelay <= 0) {
            calculateRoute(targetCenterX, targetCenterY);
            routeRecomputeDelay = 20;
        } else {
            routeRecomputeDelay--;
        }

        int routeX = targetCenterX;
        int routeY = targetCenterY;
        if (!route.isEmpty()) {
            int[] waypoint = route.get(0);
            routeX = waypoint[0];
            routeY = waypoint[1];
            int centerX = getX() + getWidth() / 2;
            int centerY = getY() + getHeight() / 2;
            if (Math.abs(routeX - centerX) < CHASE_SPEED
                    && Math.abs(routeY - centerY) < CHASE_SPEED) {
                route.remove(0);
                if (!route.isEmpty()) {
                    waypoint = route.get(0);
                    routeX = waypoint[0];
                    routeY = waypoint[1];
                }
            }
        }

        int centerX = getX() + getWidth() / 2;
        int centerY = getY() + getHeight() / 2;
        int dx = routeX > centerX ? CHASE_SPEED
                : routeX < centerX ? -CHASE_SPEED : 0;
        int dy = routeY > centerY ? CHASE_SPEED
                : routeY < centerY ? -CHASE_SPEED : 0;

        int previousX = getX();
        int previousY = getY();
        tryMove(dx, 0);
        tryMove(0, dy);

        int movedX = getX() - previousX;
        int movedY = getY() - previousY;
        if (movedX == 0 && movedY == 0 && !route.isEmpty()) {
            route.clear();
            routeRecomputeDelay = 0;
        }
        int direction = facing;
        if (movedX != 0) {
            direction = movedX < 0 ? Player.LEFT : Player.RIGHT;
        } else if (movedY != 0) {
            direction = movedY < 0 ? Player.UP : Player.DOWN;
        }

        if (movedX == 0 && movedY == 0) {
            updateAnimation(hasPositionTarget && isAtPositionTarget()
                    ? Animation.SEARCHING : Animation.IDLE, direction);
        } else {
            updateAnimation(target == null ? Animation.WALKING : Animation.RUNNING, direction);
        }
    }

    public void setChaseTarget(Player target, TileMap map, ArrayList<Furniture> furniture,
                               ArrayList<Door> doors) {
        boolean wasTargetingPlayer = this.target != null;
        this.target = target;
        hasPositionTarget = false;
        roaming = false;
        investigating = false;
        investigationSearchStartedAtNanos = 0;
        if (target == null) {
            hasLastKnownPlayerPosition = false;
        } else if (!wasTargetingPlayer) {
            playerDetectedEvent = true;
            rememberLastKnownPosition(target.getX() + target.getWidth() / 2,
                    target.getY() + target.getHeight() / 2);
        }
        this.map = map;
        this.furniture = furniture;
        this.doors = doors;
        route.clear();
        routeRecomputeDelay = 0;
    }

    public void setChaseTarget(int targetX, int targetY, TileMap map,
                               ArrayList<Furniture> furniture, ArrayList<Door> doors) {
        target = null;
        this.targetX = targetX;
        this.targetY = targetY;
        hasPositionTarget = true;
        roaming = false;
        investigating = false;
        investigationSearchStartedAtNanos = 0;
        this.map = map;
        this.furniture = furniture;
        this.doors = doors;
        route.clear();
        routeRecomputeDelay = 0;
    }

    public void updatePlayerDetection(Player player, boolean concealed,
                                      Furniture hidingSpot) {
        if (player == null || map == null || isStunned()) {
            return;
        }
        boolean concealedInsideHideable = concealed && hidingSpot != null
                && hidingSpot.isHideable();
        boolean playerJustConcealed = concealedInsideHideable && !playerWasConcealed;
        playerWasConcealed = concealedInsideHideable;
        if (playerJustConcealed) {
            rememberPlayerTile(hidingSpot.getX() + hidingSpot.getWidth() / 2,
                    hidingSpot.getY() + hidingSpot.getHeight() / 2);
            if (target != null || investigating) {
                playerHidEvent = true;
            }
        }

        int playerCenterX = player.getX() + player.getWidth() / 2;
        int playerCenterY = player.getY() + player.getHeight() / 2;
        double distance = Math.hypot(playerCenterX - (getX() + getWidth() / 2.0),
                playerCenterY - (getY() + getHeight() / 2.0));
        boolean lineOfSight = hasLineOfSight(playerCenterX, playerCenterY);

        if (target != null) {
            if (!concealedInsideHideable && lineOfSight) {
                rememberLastKnownPosition(playerCenterX, playerCenterY);
            }
            if (concealedInsideHideable || (distance > LOST_SIGHT_RADIUS && !lineOfSight)) {
                int investigateX = hasLastKnownPlayerPosition
                        ? lastKnownPlayerX : playerCenterX;
                int investigateY = hasLastKnownPlayerPosition
                        ? lastKnownPlayerY : playerCenterY;
                rememberPlayerTile(investigateX, investigateY);
                investigatePlayerPosition(investigateX, investigateY);
            }
            return;
        }

        if (concealedInsideHideable) {
            return;
        }
        if (distance <= DETECTION_RADIUS) {
            if (lineOfSight) {
                setChaseTarget(player, map, furniture, doors);
            } else if (!investigating) {
                playerDetectedEvent = true;
                rememberLastKnownPosition(playerCenterX, playerCenterY);
                rememberPlayerTile(playerCenterX, playerCenterY);
                investigatePlayerPosition(playerCenterX, playerCenterY);
            }
        }
    }

    private void investigatePlayerPosition(int x, int y) {
        setChaseTarget(x, y, map, furniture, doors);
        investigating = true;
        investigationSearchStartedAtNanos = 0;
    }

    private void rememberLastKnownPosition(int x, int y) {
        lastKnownPlayerX = x;
        lastKnownPlayerY = y;
        hasLastKnownPlayerPosition = true;
    }

    private void rememberPlayerTile(int x, int y) {
        int col = x / TileMap.TILE_SIZE;
        int row = y / TileMap.TILE_SIZE;
        if (col < 0 || row < 0 || col >= map.getCols() || row >= map.getRows()) {
            return;
        }
        long tileKey = ((long) col << 32) | (row & 0xffffffffL);
        HashMap<Long, Integer> roomMemory = rememberedPlayerTiles.get(map);
        if (roomMemory == null) {
            roomMemory = new HashMap<Long, Integer>();
            rememberedPlayerTiles.put(map, roomMemory);
        }
        Integer frequency = roomMemory.get(tileKey);
        roomMemory.put(tileKey, frequency == null ? 1 : Math.min(20, frequency + 1));
    }

    public double getDistanceTo(Player player) {
        if (player == null) {
            return Double.POSITIVE_INFINITY;
        }
        double dx = player.getX() + player.getWidth() / 2.0
                - (getX() + getWidth() / 2.0);
        double dy = player.getY() + player.getHeight() / 2.0
                - (getY() + getHeight() / 2.0);
        return Math.hypot(dx, dy);
    }

    public boolean isWithinWarningRange(Player player) {
        return !isStunned() && getDistanceTo(player) <= WARNING_RADIUS;
    }

    public boolean isWithinDetectionRange(Player player) {
        return !isStunned() && getDistanceTo(player) <= DETECTION_RADIUS;
    }

    public float getWarningIntensity(Player player) {
        if (!isWithinWarningRange(player)) {
            return 0f;
        }
        return (float) Math.max(0, 1.0 - getDistanceTo(player) / WARNING_RADIUS);
    }

    private boolean hasLineOfSight(int targetX, int targetY) {
        int startX = getX() + getWidth() / 2;
        int startY = getY() + getHeight() / 2;
        double dx = targetX - startX;
        double dy = targetY - startY;
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(dx, dy)
                / (TileMap.TILE_SIZE / 4.0)));
        for (int step = 1; step <= steps; step++) {
            int x = (int) Math.round(startX + dx * step / steps);
            int y = (int) Math.round(startY + dy * step / steps);
            Rectangle point = new Rectangle(x, y, 1, 1);
            if (map.collidesWithWall(point) || intersectsLockedDoor(point)
                    || intersectsSolidFurniture(point)) {
                return false;
            }
        }
        return true;
    }

    private boolean intersectsSolidFurniture(Rectangle bounds) {
        if (furniture == null) {
            return false;
        }
        for (Furniture item : furniture) {
            if (item.isSolid() && bounds.intersects(item.getBounds())) {
                return true;
            }
        }
        return false;
    }

    public void roam(TileMap map, ArrayList<Furniture> furniture, ArrayList<Door> doors) {
        long now = System.nanoTime();
        if (!roaming || this.map != map) {
            roaming = true;
            hasPositionTarget = false;
        }
        target = null;
        investigating = false;
        investigationSearchStartedAtNanos = 0;
        this.map = map;
        this.furniture = furniture;
        this.doors = doors;
        if (!hasPositionTarget || isAtPositionTarget() || now >= nextRoamTargetAtNanos) {
            chooseRoamTarget();
            nextRoamTargetAtNanos = now + 750_000_000L;
        }
        update();
    }

    private void chooseRoamTarget() {
        if (chooseRememberedRoamTarget()) {
            return;
        }
        int tileSize = TileMap.TILE_SIZE;
        for (int attempt = 0; attempt < 20; attempt++) {
            int col = random.nextInt(map.getCols());
            int row = random.nextInt(map.getRows());
            int candidateX = col * tileSize + tileSize / 2;
            int candidateY = row * tileSize + tileSize / 2;
            Rectangle bounds = new Rectangle(candidateX - getWidth() / 2,
                    candidateY - getHeight() / 2, getWidth(), getHeight());
            if (!isValidRoamTarget(candidateX, candidateY, bounds, tileSize)) {
                continue;
            }
            targetX = candidateX;
            targetY = candidateY;
            hasPositionTarget = true;
            return;
        }
        targetX = getX() + getWidth() / 2;
        targetY = getY() + getHeight() / 2;
        hasPositionTarget = true;
    }

    private boolean chooseRememberedRoamTarget() {
        HashMap<Long, Integer> roomMemory = rememberedPlayerTiles.get(map);
        if (roomMemory == null || roomMemory.isEmpty() || random.nextDouble() >= 0.4) {
            return false;
        }
        int totalWeight = 0;
        for (int frequency : roomMemory.values()) {
            totalWeight += frequency;
        }
        int selectedWeight = random.nextInt(totalWeight);
        for (Map.Entry<Long, Integer> entry : roomMemory.entrySet()) {
            selectedWeight -= entry.getValue();
            if (selectedWeight < 0) {
                long tileKey = entry.getKey();
                int col = (int) (tileKey >> 32);
                int row = (int) tileKey;
                int candidateX = col * TileMap.TILE_SIZE + TileMap.TILE_SIZE / 2;
                int candidateY = row * TileMap.TILE_SIZE + TileMap.TILE_SIZE / 2;
                Rectangle bounds = new Rectangle(candidateX - getWidth() / 2,
                        candidateY - getHeight() / 2, getWidth(), getHeight());
                if (!isValidRoamTarget(candidateX, candidateY, bounds, TileMap.TILE_SIZE)) {
                    return false;
                }
                targetX = candidateX;
                targetY = candidateY;
                hasPositionTarget = true;
                return true;
            }
        }
        return false;
    }

    private boolean isValidRoamTarget(int candidateX, int candidateY,
                                      Rectangle bounds, int tileSize) {
        if (map.collidesWithWall(bounds) || intersectsLockedDoor(bounds)
                || Math.abs(candidateX - (getX() + getWidth() / 2))
                        + Math.abs(candidateY - (getY() + getHeight() / 2)) < tileSize) {
            return false;
        }
        if (furniture != null) {
            for (Furniture item : furniture) {
                if (item.isSolid() && bounds.intersects(item.getBounds())) {
                    return false;
                }
            }
        }
        return true;
    }

    private void calculateRoute(int targetX, int targetY) {
        route.clear();
        if (map == null) {
            return;
        }
        int cols = map.getCols();
        int rows = map.getRows();
        int startCol = (getX() + getWidth() / 2) / TileMap.TILE_SIZE;
        int startRow = (getY() + getHeight() / 2) / TileMap.TILE_SIZE;
        int goalCol = targetX / TileMap.TILE_SIZE;
        int goalRow = targetY / TileMap.TILE_SIZE;
        if (startCol < 0 || startRow < 0 || startCol >= cols || startRow >= rows
                || goalCol < 0 || goalRow < 0 || goalCol >= cols || goalRow >= rows) {
            return;
        }

        int[][] previous = new int[rows][cols];
        boolean[][] visited = new boolean[rows][cols];
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                previous[row][col] = -1;
            }
        }
        ArrayList<Integer> queue = new ArrayList<Integer>();
        queue.add(startRow * cols + startCol);
        visited[startRow][startCol] = true;
        int[] directions = { 0, -1, 1, 0, 0, 1, -1, 0 };
        for (int index = 0; index < queue.size(); index++) {
            int current = queue.get(index);
            int row = current / cols;
            int col = current % cols;
            if (row == goalRow && col == goalCol) {
                break;
            }
            for (int direction = 0; direction < directions.length; direction += 2) {
                int nextCol = col + directions[direction];
                int nextRow = row + directions[direction + 1];
                if (nextCol < 0 || nextRow < 0 || nextCol >= cols || nextRow >= rows
                        || visited[nextRow][nextCol]
                        || !isRouteTileOpen(nextCol, nextRow, goalCol, goalRow)) {
                    continue;
                }
                visited[nextRow][nextCol] = true;
                previous[nextRow][nextCol] = current;
                queue.add(nextRow * cols + nextCol);
            }
        }

        if (!visited[goalRow][goalCol]) {
            return;
        }
        ArrayList<int[]> reverseRoute = new ArrayList<int[]>();
        int current = goalRow * cols + goalCol;
        while (current != startRow * cols + startCol) {
            int row = current / cols;
            int col = current % cols;
            reverseRoute.add(new int[] {
                    col * TileMap.TILE_SIZE + TileMap.TILE_SIZE / 2,
                    row * TileMap.TILE_SIZE + TileMap.TILE_SIZE / 2
            });
            current = previous[row][col];
        }
        for (int index = reverseRoute.size() - 1; index >= 0; index--) {
            route.add(reverseRoute.get(index));
        }
    }

    private boolean isRouteTileOpen(int col, int row, int goalCol, int goalRow) {
        int centerX = col * TileMap.TILE_SIZE + TileMap.TILE_SIZE / 2;
        int centerY = row * TileMap.TILE_SIZE + TileMap.TILE_SIZE / 2;
        Rectangle bounds = new Rectangle(centerX - getWidth() / 2,
                centerY - getHeight() / 2, getWidth(), getHeight());
        if (map.collidesWithWall(bounds) || intersectsLockedDoor(bounds)) {
            return false;
        }
        if (col == goalCol && row == goalRow) {
            return true;
        }
        return !intersectsSolidFurniture(bounds);
    }

    public void enterRoom(int col, int row, TileMap map, ArrayList<Furniture> furniture,
                          ArrayList<Door> doors, Player target) {
        setChaseTarget(target, map, furniture, doors);
        if (placeAtTile(col, row)) {
            return;
        }

        for (int distance = 1; distance < map.getCols() + map.getRows(); distance++) {
            for (int candidateRow = 0; candidateRow < map.getRows(); candidateRow++) {
                for (int candidateCol = 0; candidateCol < map.getCols(); candidateCol++) {
                    if (Math.abs(candidateCol - col) + Math.abs(candidateRow - row) == distance
                            && placeAtTile(candidateCol, candidateRow)) {
                        return;
                    }
                }
            }
        }
        throw new IllegalStateException("No safe tile is available for the caretaker.");
    }

    private boolean placeAtTile(int col, int row) {
        int tile = TileMap.TILE_SIZE;
        int x = col * tile + (tile - getWidth()) / 2;
        int y = row * tile + (tile - getHeight()) / 2;
        Rectangle bounds = new Rectangle(x, y, getWidth(), getHeight());
        if (map.collidesWithWall(bounds)
                || intersectsLockedDoor(bounds)
                || (target != null && bounds.intersects(target.getBounds()))) {
            return false;
        }
        if (furniture != null) {
            for (Furniture item : furniture) {
                if (item.isSolid() && bounds.intersects(item.getBounds())) {
                    return false;
                }
            }
        }
        setX(x);
        setY(y);
        return true;
    }

    private void tryMove(int dx, int dy) {
        if (dx == 0 && dy == 0) {
            return;
        }
        Rectangle next = new Rectangle(getX() + dx, getY() + dy, getWidth(), getHeight());
        if (map.collidesWithWall(next)) {
            return;
        }
        if (intersectsLockedDoor(next)) {
            return;
        }
        if (furniture != null) {
            for (Furniture item : furniture) {
                if (item.isSolid() && next.intersects(item.getBounds())) {
                    return;
                }
            }
        }
        setX(getX() + dx);
        setY(getY() + dy);
    }

    private boolean intersectsLockedDoor(Rectangle bounds) {
        if (doors == null) {
            return false;
        }
        for (Door door : doors) {
            if (door.isLocked() && bounds.intersects(door.getBounds())) {
                return true;
            }
        }
        return false;
    }

    private boolean isAtPositionTarget() {
        int centerX = getX() + getWidth() / 2;
        int centerY = getY() + getHeight() / 2;
        return Math.abs(targetX - centerX) <= CHASE_SPEED
                && Math.abs(targetY - centerY) <= CHASE_SPEED;
    }

    private void updateAnimation(Animation nextAnimation, int direction) {
        boolean directional = nextAnimation == Animation.WALKING
                || nextAnimation == Animation.RUNNING;
        if (animation != nextAnimation || (directional && facing != direction)) {
            animationFrame = 0;
            animationTimer = 0;
        }
        animation = nextAnimation;
        if (animation == Animation.STUNNED) {
            setStunnedSpriteBox();
        } else {
            setNormalSpriteBox();
        }
        if (directional) {
            facing = direction;
        }

        if (animation == Animation.IDLE) {
            setSprite(idleImage);
            return;
        }

        if (animation == Animation.STUNNED) {
            long stunElapsedNanos = STUN_DURATION_SECONDS * 1_000_000_000L
                    - Math.max(0L, stunnedUntilNanos - System.nanoTime());
            if (stunElapsedNanos < 80_000_000L) {
                animationFrame = 0;
                setSprite(fallFrames[0]);
            } else if (stunElapsedNanos < 160_000_000L) {
                animationFrame = 1;
                setSprite(fallFrames[1]);
            } else if (stunElapsedNanos < 240_000_000L) {
                setSprite(fallFrames[2]);
                animationFrame = 0;
            } else {
                if (animationFrame >= downedFrames.length) {
                    animationFrame = 0;
                }
                if (++animationTimer >= STUN_FRAME_DELAY) {
                    animationFrame = (animationFrame + 1) % downedFrames.length;
                    animationTimer = 0;
                }
                setSprite(downedFrames[animationFrame]);
            }
            return;
        }

        Image[] frames;
        int frameDelay;
        if (animation == Animation.WALKING) {
            frames = walkingFrames[direction];
            frameDelay = WALK_FRAME_DELAY;
        } else if (animation == Animation.RUNNING) {
            frames = runningFrames[direction];
            frameDelay = RUN_FRAME_DELAY;
        } else {
            frames = searchingFrames;
            frameDelay = SEARCH_FRAME_DELAY;
        }

        if (++animationTimer >= frameDelay) {
            animationFrame = (animationFrame + 1) % frames.length;
            animationTimer = 0;
        }
        setSprite(frames[animationFrame]);
    }

    private void setNormalSpriteBox() {
        setSpriteBox(GameObject.CHARACTER_SIZE, SPRITE_HEIGHT,
                -(GameObject.CHARACTER_SIZE - getWidth()) / 2,
                getHeight() - SPRITE_HEIGHT * 15 / 16);
    }

    private void setStunnedSpriteBox() {
        int stunnedWidth = GameObject.CHARACTER_SIZE * 115 / 100;
        int stunnedHeight = SPRITE_HEIGHT * 115 / 100;
        setSpriteBox(stunnedWidth, stunnedHeight,
                -(stunnedWidth - getWidth()) / 2,
                getHeight() - stunnedHeight * 15 / 16);
    }

    private static Image[][] loadDirectionalFrames(String folder) {
        Image[][] framesByDirection = new Image[DIRECTIONS.length][8];
        for (int direction = 0; direction < DIRECTIONS.length; direction++) {
            for (int frame = 0; frame < framesByDirection[direction].length; frame++) {
                framesByDirection[direction][frame] = AssetLoader.load(folder + "/"
                        + DIRECTIONS[direction] + "_0" + (frame + 1) + ".png");
            }
        }
        return framesByDirection;
    }

    private static Image[][] loadWalkingFrames(String folder) {
        Image[][] framesByDirection = new Image[WALKING_DIRECTIONS.length][8];
        for (int direction = 0; direction < WALKING_DIRECTIONS.length; direction++) {
            String directionName = WALKING_DIRECTIONS[direction];
            for (int frame = 0; frame < framesByDirection[direction].length; frame++) {
                framesByDirection[direction][frame] = AssetLoader.load(folder + "/"
                        + directionName + "/" + directionName + "_0" + (frame + 1) + ".png");
            }
        }
        return framesByDirection;
    }

    private static Image[] loadNamedFrames(String folder, String prefix, int frameCount) {
        Image[] frames = new Image[frameCount];
        for (int frame = 0; frame < frames.length; frame++) {
            frames[frame] = AssetLoader.load(folder + "/" + prefix + "_0"
                    + (frame + 1) + ".png");
        }
        return frames;
    }

    private static Image[] loadFrames(String folder, String prefix) {
        Image[] frames = new Image[8];
        for (int frame = 0; frame < frames.length; frame++) {
            frames[frame] = AssetLoader.load(folder + "/" + prefix + "_0"
                    + (frame + 1) + ".png");
        }
        return frames;
    }

    public void stun() {
        stunnedUntilNanos = System.nanoTime() + STUN_DURATION_SECONDS * 1_000_000_000L;
        updateAnimation(Animation.STUNNED, facing);
    }

    public boolean isStunned() {
        return System.nanoTime() < stunnedUntilNanos;
    }

    public boolean isChasingPlayer() {
        return target != null && !isStunned();
    }

    public boolean isInvestigating() {
        return investigating && !isStunned();
    }

    public boolean consumePlayerDetectedEvent() {
        boolean event = playerDetectedEvent;
        playerDetectedEvent = false;
        return event;
    }

    public boolean consumePlayerHidEvent() {
        boolean event = playerHidEvent;
        playerHidEvent = false;
        return event;
    }

    public boolean consumeInvestigationSearchStartedEvent() {
        boolean event = investigationSearchStartedEvent;
        investigationSearchStartedEvent = false;
        return event;
    }

    public void draw(Graphics2D g) {
        if (!drawSpriteIfAvailable(g)) {
            g.setColor(Color.RED);                              // PLACEHOLDER: red circle
            g.fillOval(getX(), getY(), getWidth(), getHeight());
            g.setColor(Color.BLACK);
            g.drawOval(getX(), getY(), getWidth(), getHeight());
        }
    }
}
