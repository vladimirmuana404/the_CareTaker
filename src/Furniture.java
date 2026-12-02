import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Polygon;
import java.awt.Rectangle;

// OOP - INHERITANCE: Furniture IS-A GameObject.
// OOP - ABSTRACTION: Furniture also implements Interactable (press E on it).
// Beds, wardrobes, desks, sofas, crates, plants and rugs are all this one class.
public class Furniture extends GameObject implements Interactable {

    private static final String[] PUZZLE_SHAPE_SEQUENCE = {
        "TRIANGLE", "CIRCLE", "SQUARE", "STAR"
    };

    private String name;          // e.g. "bed" (also used for the placeholder label)
    private boolean solid;        // true = blocks the player. false = decoration (rug)
    private boolean hideable;     // Phase 4: the player will be able to hide here
    private String description;   // text shown when the player presses E
    private String keyDoorId;
    private String keyHint;
    private boolean keyRevealed;
    private boolean keyOnLeft;
    private Image keyImage;
    private boolean flashlightPickup;
    private boolean flashlightCollected;
    private boolean baseballBatPickup;
    private boolean baseballBatCollected;
    private String puzzleShape;
    private int puzzleNumber;
    private boolean shapeGuide;
    private boolean puzzleDiscovered;

    // Position and size are given in TILES, then converted to pixels.
    public Furniture(String spriteFile, int col, int row, int widthInTiles, int heightInTiles,
                     boolean solid, boolean hideable, String description) {
        this(spriteFile, col, row, widthInTiles, heightInTiles, solid, hideable, description, null, null);
    }

    public Furniture(String spriteFile, int col, int row, int widthInTiles, int heightInTiles,
                     boolean solid, boolean hideable, String description,
                     String keyDoorId, String keyHint) {
        this(spriteFile, col, row, widthInTiles, heightInTiles, solid, hideable,
                description, keyDoorId, keyHint, false);
    }

    public Furniture(String spriteFile, int col, int row, int widthInTiles, int heightInTiles,
                     boolean solid, boolean hideable, String description,
                     String keyDoorId, String keyHint, boolean flashlightPickup) {
        this(spriteFile, col, row, widthInTiles, heightInTiles, solid, hideable,
                description, keyDoorId, keyHint, flashlightPickup, false);
    }

    public Furniture(String spriteFile, int col, int row, int widthInTiles, int heightInTiles,
                     boolean solid, boolean hideable, String description,
                     String keyDoorId, String keyHint, boolean flashlightPickup,
                     boolean baseballBatPickup) {
        this(spriteFile, col, row, widthInTiles, heightInTiles, solid, hideable,
                description, keyDoorId, keyHint, flashlightPickup, baseballBatPickup, false);
    }

    public Furniture(String spriteFile, int col, int row, int widthInTiles, int heightInTiles,
                     boolean solid, boolean hideable, String description,
                     String keyDoorId, String keyHint, boolean flashlightPickup,
                     boolean baseballBatPickup, boolean keyOnLeft) {
        super(col * TileMap.TILE_SIZE, row * TileMap.TILE_SIZE,
              widthInTiles * TileMap.TILE_SIZE, heightInTiles * TileMap.TILE_SIZE);
        this.name = spriteFile.replace(".png", "");
        this.solid = solid;
        this.hideable = hideable;
        this.description = description;
        this.keyDoorId = keyDoorId;
        this.keyHint = keyHint;
        this.keyOnLeft = keyOnLeft;
        if (keyDoorId != null) {
            keyImage = AssetLoader.load("images/items/bedroom_key.png");
        }
        this.flashlightPickup = flashlightPickup;
        this.baseballBatPickup = baseballBatPickup;

        if (flashlightPickup) {
            setSprite(AssetLoader.load("images/items/flashlight.png"));
            int spriteSize = TileMap.TILE_SIZE * 2 / 3;
            setSpriteBox(spriteSize, spriteSize,
                    (getWidth() - spriteSize) / 2, (getHeight() - spriteSize) / 2);
        } else if (baseballBatPickup) {
            setSprite(AssetLoader.load("images/items/baseball_bat.png"));
            int spriteSize = TileMap.TILE_SIZE * 2 / 3;
            setSpriteBox(spriteSize, spriteSize,
                    (getWidth() - spriteSize) / 2, (getHeight() - spriteSize) / 2);
        } else {
            // ASSET LINK: furniture pictures live in assets/images/furniture/
            setSprite(AssetLoader.load("images/furniture/" + spriteFile));
        }
    }

    public Furniture(int col, int row, String puzzleShape, int puzzleNumber,
                     boolean shapeGuide) {
        super(col * TileMap.TILE_SIZE, row * TileMap.TILE_SIZE,
                TileMap.TILE_SIZE, TileMap.TILE_SIZE);
        if (shapeGuide ? puzzleShape != null || puzzleNumber != 0
                : !isKnownPuzzleShape(puzzleShape) || puzzleNumber < 0
                        || puzzleNumber > 9) {
            throw new IllegalArgumentException("Invalid puzzle note.");
        }
        this.name = shapeGuide ? "shape guide" : "scratched paper";
        this.solid = false;
        this.hideable = false;
        this.description = "";
        this.puzzleShape = puzzleShape;
        this.puzzleNumber = puzzleNumber;
        this.shapeGuide = shapeGuide;
    }

    public boolean isSolid() { return solid && !flashlightCollected && !baseballBatCollected; }
    public boolean isHideable() { return hideable; }
    public boolean hasKey() { return keyDoorId != null; }
    public boolean hasRevealedKey() { return keyDoorId != null && keyRevealed; }
    public String getKeyHint() { return keyHint; }
    public String getKeyDoorId() { return keyDoorId; }
    public boolean isFlashlightCollected() { return flashlightCollected; }
    public boolean isBaseballBatCollected() { return baseballBatCollected; }
    public boolean isPuzzleNote() { return shapeGuide || puzzleShape != null; }
    public boolean isShapeGuide() { return shapeGuide; }
    public boolean isScratchedPaper() { return puzzleShape != null; }
    public boolean isPuzzleDiscovered() { return puzzleDiscovered; }
    public String getPuzzleShape() { return puzzleShape; }
    public int getPuzzleNumber() { return puzzleNumber; }

    public String getPuzzleNoteText() {
        if (shapeGuide) {
            StringBuilder guide = new StringBuilder("Back Exit shape order");
            for (String shape : PUZZLE_SHAPE_SEQUENCE) {
                guide.append("\n").append(formatPuzzleShape(shape));
            }
            return guide.toString();
        }
        return formatPuzzleShape(puzzleShape) + " = " + puzzleNumber;
    }

    private String formatPuzzleShape(String shape) {
        return shape.substring(0, 1) + shape.substring(1).toLowerCase();
    }

    public void discoverPuzzleNote() {
        if (!isPuzzleNote()) {
            throw new IllegalStateException("This furniture is not a puzzle note.");
        }
        puzzleDiscovered = true;
    }

    public void restoreSavedState(String savedKeyDoorId, boolean savedKeyRevealed,
                                  boolean savedFlashlightCollected,
                                  boolean savedBaseballBatCollected) {
        restoreSavedState(savedKeyDoorId, savedKeyRevealed, savedFlashlightCollected,
                savedBaseballBatCollected, false);
    }

    public void restoreSavedState(String savedKeyDoorId, boolean savedKeyRevealed,
                                  boolean savedFlashlightCollected,
                                  boolean savedBaseballCollected,
                                  boolean savedPuzzleDiscovered) {
        if ((savedKeyDoorId != null && !savedKeyDoorId.equals(keyDoorId))
                || (savedKeyRevealed && savedKeyDoorId == null)
                || (savedFlashlightCollected && !flashlightPickup)
                || (savedBaseballCollected && !baseballBatPickup)
                || (savedPuzzleDiscovered && !isPuzzleNote())) {
            throw new IllegalArgumentException("Saved furniture state does not match the room.");
        }
        keyDoorId = savedKeyDoorId;
        keyRevealed = savedKeyRevealed;
        flashlightCollected = savedFlashlightCollected;
        baseballBatCollected = savedBaseballCollected;
        puzzleDiscovered = savedPuzzleDiscovered;
    }

    private static boolean isKnownPuzzleShape(String shape) {
        return "TRIANGLE".equals(shape) || "CIRCLE".equals(shape)
                || "SQUARE".equals(shape) || "STAR".equals(shape);
    }

    public boolean revealKey() {
        if (keyDoorId == null || keyRevealed) {
            return false;
        }
        keyRevealed = true;
        return true;
    }

    public Rectangle getKeyBounds() {
        int size = 24;
        int keyX = keyOnLeft ? getX() - size - 4 : getX() + getWidth() + 4;
        return new Rectangle(keyX,
                getY() + (getHeight() - size) / 2, size, size);
    }

    public boolean isKeyTouching(Rectangle bounds) {
        return hasRevealedKey() && bounds.intersects(getKeyBounds());
    }

    public String takeKeyDoorId() {
        if (!keyRevealed) {
            return null;
        }
        String unlockedDoorId = keyDoorId;
        if (unlockedDoorId != null) {
            keyDoorId = null;
            keyRevealed = false;
        }
        return unlockedDoorId;
    }

    public boolean takeFlashlight() {
        if (!hasAvailableFlashlight()) {
            return false;
        }
        flashlightCollected = true;
        return true;
    }

    public boolean hasAvailableFlashlight() {
        return flashlightPickup && !flashlightCollected;
    }

    public boolean hasAvailableBaseballBat() {
        return baseballBatPickup && !baseballBatCollected;
    }

    public boolean takeBaseballBat() {
        if (!hasAvailableBaseballBat()) {
            return false;
        }
        baseballBatCollected = true;
        return true;
    }

    // Interface method (Interactable)
    public String interact() {
        if (hideable) {
            return description + " (A good hiding spot.)";
        }
        return description;
    }

    public void update() {
        // Furniture doesn't move.
    }

    // OOP - POLYMORPHISM: Furniture's own version of draw()
    public void draw(Graphics2D g) {
        if (isPuzzleNote()) {
            drawPuzzleNote(g);
            return;
        }
        if (flashlightCollected || baseballBatCollected) {
            return;
        }
        if (!drawSpriteIfAvailable(g)) {
            // PLACEHOLDER: colored box with the furniture name written on it
            if (solid) {
                g.setColor(new Color(110, 78, 50));
            } else {
                g.setColor(new Color(120, 40, 44));
            }
            g.fillRect(getX(), getY(), getWidth(), getHeight());
            g.setColor(Color.BLACK);
            g.drawRect(getX(), getY(), getWidth(), getHeight());
            g.setColor(Color.WHITE);
            g.setFont(new Font("Monospaced", Font.PLAIN, 11));
            g.drawString(name, getX() + 4, getY() + 16);
        }
        drawRevealedKey(g);
    }

    private void drawPuzzleNote(Graphics2D g) {
        int x = getX() + 5;
        int y = getY() + 5;
        int width = getWidth() - 10;
        int height = getHeight() - 10;
        g.setColor(new Color(0, 0, 0, 90));
        g.fillRect(x + 2, y + 2, width, height);
        g.setColor(shapeGuide ? new Color(225, 214, 176) : new Color(239, 230, 202));
        g.fillRect(x, y, width, height);
        g.setColor(puzzleDiscovered ? new Color(80, 120, 74) : new Color(92, 72, 54));
        g.drawRect(x, y, width, height);
        if (shapeGuide) {
            g.setColor(new Color(92, 72, 54));
            int centerY = y + height / 2;
            for (int i = 0; i < PUZZLE_SHAPE_SEQUENCE.length; i++) {
                int centerX = x + 4 + i * 4;
                drawPuzzleShape(g, PUZZLE_SHAPE_SEQUENCE[i], centerX, centerY, 2);
                if (i < PUZZLE_SHAPE_SEQUENCE.length - 1) {
                    g.drawLine(centerX + 2, centerY, centerX + 4, centerY);
                }
            }
        } else {
            g.setColor(new Color(114, 43, 42));
            drawPuzzleShape(g, puzzleShape, x + 8, y + height / 2, 4);
            g.setFont(new Font("Monospaced", Font.BOLD, 7));
            g.drawString("=", x + 13, y + height / 2 + 3);
            g.drawString(Integer.toString(puzzleNumber), x + 17, y + height / 2 + 3);
        }
    }

    private void drawPuzzleShape(Graphics2D g, String shape, int centerX, int centerY, int size) {
        if ("CIRCLE".equals(shape)) {
            g.fillOval(centerX - size, centerY - size, size * 2, size * 2);
        } else if ("SQUARE".equals(shape)) {
            g.fillRect(centerX - size, centerY - size, size * 2, size * 2);
        } else if ("TRIANGLE".equals(shape)) {
            g.fillPolygon(new int[] { centerX, centerX - size, centerX + size },
                    new int[] { centerY - size, centerY + size, centerY + size }, 3);
        } else {
            Polygon star = new Polygon();
            for (int i = 0; i < 10; i++) {
                double angle = -Math.PI / 2 + i * Math.PI / 5;
                int radius = i % 2 == 0 ? size : size / 2;
                star.addPoint(centerX + (int) (Math.cos(angle) * radius),
                        centerY + (int) (Math.sin(angle) * radius));
            }
            g.fillPolygon(star);
        }
    }

    private void drawRevealedKey(Graphics2D g) {
        if (!hasRevealedKey()) {
            return;
        }
        Rectangle bounds = getKeyBounds();
        if (keyImage != null) {
            g.drawImage(keyImage, bounds.x, bounds.y, bounds.width, bounds.height, null);
            return;
        }
        g.setColor(new Color(250, 210, 90));
        g.fillOval(bounds.x + 2, bounds.y + 5, 12, 12);
        g.setColor(new Color(40, 34, 28));
        g.fillOval(bounds.x + 6, bounds.y + 9, 4, 4);
        g.setColor(new Color(250, 210, 90));
        g.fillRect(bounds.x + 12, bounds.y + 9, 10, 4);
        g.fillRect(bounds.x + 18, bounds.y + 13, 3, 5);
    }
}
