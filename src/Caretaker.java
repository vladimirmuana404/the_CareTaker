import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Random;

// OOP - INHERITANCE: Caretaker IS-A GameObject.
public class Caretaker extends GameObject {

    public static final int STUN_DURATION_SECONDS = 15;
    private static final int CHASE_SPEED = 1;
    private static final int SPRITE_HEIGHT = GameObject.CHARACTER_SIZE * 3 / 2;
    private static final int WALK_FRAME_DELAY = 7;
    private static final int RUN_FRAME_DELAY = 4;
    private static final int SEARCH_FRAME_DELAY = 8;

    private enum Animation {
        IDLE, WALKING, RUNNING, SEARCHING
    }

    private static final String[] DIRECTIONS = { "up", "down", "left", "right" };

    private long stunnedUntilNanos;
    private Player target;
    private int targetX;
    private int targetY;
    private boolean hasPositionTarget;
    private boolean roaming;
    private int roamFrame;
    private TileMap map;
    private ArrayList<Furniture> furniture;
    private final Random random = new Random();
    private long nextRoamTargetAtNanos;
    private final Image idleImage;
    private final Image[][] walkingFrames;
    private final Image[][] runningFrames;
    private final Image[] searchingFrames;
    private Animation animation = Animation.IDLE;
    private int facing = Player.DOWN;
    private int animationFrame;
    private int animationTimer;

    public Caretaker(int col, int row) {
        super(col * TileMap.TILE_SIZE + 10, row * TileMap.TILE_SIZE + 12, 28, 24);
        setCharacterSprite();                // same idea as the player
        setSpriteBox(GameObject.CHARACTER_SIZE, SPRITE_HEIGHT,
                -(GameObject.CHARACTER_SIZE - getWidth()) / 2,
                getHeight() - SPRITE_HEIGHT * 15 / 16);
        idleImage = AssetLoader.load("images/caretaker/idle.png");
        walkingFrames = loadDirectionalFrames("images/caretaker/walking");
        runningFrames = loadDirectionalFrames("images/caretaker/running");
        searchingFrames = loadFrames("images/caretaker/searching", "search");
        setSprite(idleImage);
    }

    // OOP - POLYMORPHISM:
    public void update() {
        if (isStunned() || (target == null && !hasPositionTarget) || map == null) {
            updateAnimation(Animation.IDLE, facing);
            return;
        }

        int targetCenterX = target == null
                ? targetX : target.getX() + target.getWidth() / 2;
        int targetCenterY = target == null
                ? targetY : target.getY() + target.getHeight() / 2;
        int centerX = getX() + getWidth() / 2;
        int centerY = getY() + getHeight() / 2;

        int dx = targetCenterX > centerX ? CHASE_SPEED
                : targetCenterX < centerX ? -CHASE_SPEED : 0;
        int dy = targetCenterY > centerY ? CHASE_SPEED
                : targetCenterY < centerY ? -CHASE_SPEED : 0;

        int previousX = getX();
        int previousY = getY();
        tryMove(dx, 0);
        tryMove(0, dy);

        int movedX = getX() - previousX;
        int movedY = getY() - previousY;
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

    public void setChaseTarget(Player target, TileMap map, ArrayList<Furniture> furniture) {
        this.target = target;
        hasPositionTarget = false;
        roaming = false;
        this.map = map;
        this.furniture = furniture;
    }

    public void setChaseTarget(int targetX, int targetY, TileMap map,
                               ArrayList<Furniture> furniture) {
        target = null;
        this.targetX = targetX;
        this.targetY = targetY;
        hasPositionTarget = true;
        roaming = false;
        this.map = map;
        this.furniture = furniture;
    }

    public void roam(TileMap map, ArrayList<Furniture> furniture) {
        long now = System.nanoTime();
        if (!roaming || this.map != map) {
            roaming = true;
            hasPositionTarget = false;
            roamFrame = 0;
        }
        target = null;
        this.map = map;
        this.furniture = furniture;
        if (!hasPositionTarget || isAtPositionTarget() || now >= nextRoamTargetAtNanos) {
            chooseRoamTarget();
            nextRoamTargetAtNanos = now + 750_000_000L;
        }
        if (++roamFrame < 3){
            update();
        } else {
            roamFrame = 0;
        }
    }

    private void chooseRoamTarget() {
        int tileSize = TileMap.TILE_SIZE;
        for (int attempt = 0; attempt < 20; attempt++) {
            int col = random.nextInt(map.getCols());
            int row = random.nextInt(map.getRows());
            int candidateX = col * tileSize + tileSize / 2;
            int candidateY = row * tileSize + tileSize / 2;
            Rectangle bounds = new Rectangle(candidateX - getWidth() / 2,
                    candidateY - getHeight() / 2, getWidth(), getHeight());
            if (map.collidesWithWall(bounds)
                    || (Math.abs(candidateX - (getX() + getWidth() / 2))
                            + Math.abs(candidateY - (getY() + getHeight() / 2)) < tileSize)) {
                continue;
            }
            boolean blocked = false;
            if (furniture != null) {
                for (Furniture item : furniture) {
                    if (item.isSolid() && bounds.intersects(item.getBounds())) {
                        blocked = true;
                        break;
                    }
                }
            }
            if (!blocked) {
                targetX = candidateX;
                targetY = candidateY;
                hasPositionTarget = true;
                return;
            }
        }
        targetX = getX() + getWidth() / 2;
        targetY = getY() + getHeight() / 2;
        hasPositionTarget = true;
    }

    public void enterRoom(int col, int row, TileMap map, ArrayList<Furniture> furniture,
                          Player target) {
        setChaseTarget(target, map, furniture);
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
        if (directional) {
            facing = direction;
        }

        if (animation == Animation.IDLE) {
            setSprite(idleImage);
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
        updateAnimation(Animation.IDLE, facing);
    }

    public boolean isStunned() {
        return System.nanoTime() < stunnedUntilNanos;
    }

    public boolean isChasingPlayer() {
        return target != null && !isStunned();
    }

    public void draw(Graphics2D g) {
        if (!drawSpriteIfAvailable(g)) {
            g.setColor(Color.RED);                              // PLACEHOLDER: red circle
            g.fillOval(getX(), getY(), getWidth(), getHeight());
            g.setColor(Color.BLACK);
            g.drawOval(getX(), getY(), getWidth(), getHeight());
        }
        if (isStunned()) {
            g.setColor(new Color(150, 220, 255));
            g.setFont(new Font("Monospaced", Font.BOLD, 10));
            g.drawString("STUNNED", getX() - 6, getY() - 18);
        }
    }
}
