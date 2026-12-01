import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;

// OOP - INHERITANCE: Caretaker IS-A GameObject.
public class Caretaker extends GameObject {

    public static final int STUN_DURATION_SECONDS = 15;
    private static final int CHASE_SPEED = 1;

    private long stunnedUntilNanos;
    private Player target;
    private int targetX;
    private int targetY;
    private boolean hasPositionTarget;
    private TileMap map;
    private ArrayList<Furniture> furniture;

    public Caretaker(int col, int row) {
        super(col * TileMap.TILE_SIZE + 10, row * TileMap.TILE_SIZE + 12, 28, 24);
        setCharacterSprite();                // same idea as the player
        // ASSET LINK: assets/images/caretaker.png
        setSprite(AssetLoader.load("images/caretaker.png"));
    }

    // OOP - POLYMORPHISM:
    public void update() {
        if (isStunned() || (target == null && !hasPositionTarget) || map == null) {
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

        tryMove(dx, 0);
        tryMove(0, dy);
    }

    public void setChaseTarget(Player target, TileMap map, ArrayList<Furniture> furniture) {
        this.target = target;
        hasPositionTarget = false;
        this.map = map;
        this.furniture = furniture;
    }

    public void setChaseTarget(int targetX, int targetY, TileMap map,
                               ArrayList<Furniture> furniture) {
        target = null;
        this.targetX = targetX;
        this.targetY = targetY;
        hasPositionTarget = true;
        this.map = map;
        this.furniture = furniture;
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

    public void stun() {
        stunnedUntilNanos = System.nanoTime() + STUN_DURATION_SECONDS * 1_000_000_000L;
    }

    public boolean isStunned() {
        return System.nanoTime() < stunnedUntilNanos;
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
