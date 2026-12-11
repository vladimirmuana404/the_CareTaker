import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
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
    private boolean keyBelow;
    private Image keyImage;
    private boolean flashlightPickup;
    private boolean flashlightCollected;
    private boolean baseballBatPickup;
    private boolean baseballBatCollected;
    private int fuseNumber;
    private boolean hiddenFuseRevealed;
    private boolean fuseCollected;
    private boolean hiddenFuseContainer;
    private Image fuseImage;
    private String droppedItemType;
    private String droppedDoorId;
    private int droppedFuseNumber;
    private boolean droppedItemCollected;
    private String puzzleShape;
    private int puzzleNumber;
    private String clueText;
    private boolean shapeGuide;
    private boolean puzzleDiscovered;
    private Image puzzlePaperImage;
    private boolean tabletopClock;
    private boolean generator;

    // Position and size are given in TILES, then converted to pixels.
    public Furniture(String spriteFile, int col, int row, int widthInTiles, int heightInTiles,
                     boolean solid, boolean hideable, String description) {
        this(spriteFile, col, row, widthInTiles, heightInTiles, solid, hideable, description, null, null);
    }

    private void drawFuse(Graphics2D g) {
        int size = TileMap.TILE_SIZE * 2 / 3;
        int fuseX = getX() + (getWidth() - size) / 2;
        int fuseY = getY() + (getHeight() - size) / 2;
        if (fuseImage != null) {
            g.drawImage(fuseImage, fuseX, fuseY, size, size, null);
        }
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
        this(spriteFile, col, row, widthInTiles, heightInTiles, solid, hideable,
                description, keyDoorId, keyHint, flashlightPickup,
                baseballBatPickup, keyOnLeft, false);
    }

    public Furniture(String spriteFile, int col, int row, int widthInTiles, int heightInTiles,
                     boolean solid, boolean hideable, String description,
                     String keyDoorId, String keyHint, boolean flashlightPickup,
                     boolean baseballBatPickup, boolean keyOnLeft, boolean keyBelow) {
        super(col * TileMap.TILE_SIZE, row * TileMap.TILE_SIZE,
              widthInTiles * TileMap.TILE_SIZE, heightInTiles * TileMap.TILE_SIZE);
        this.name = spriteFile.replace(".png", "");
        this.solid = solid;
        this.hideable = hideable;
        this.description = description;
        this.keyDoorId = keyDoorId;
        this.keyHint = keyHint;
        this.keyOnLeft = keyOnLeft;
        this.keyBelow = keyBelow;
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
            if ("tabletop_clock.png".equals(spriteFile)) {
                tabletopClock = true;
                int clockSize = TileMap.TILE_SIZE / 2;
                setSpriteBox(clockSize, clockSize,
                        (getWidth() - clockSize) / 2,
                        (getHeight() - clockSize) / 2 - 16);
            }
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
        puzzlePaperImage = AssetLoader.load("images/puzzle/paper.png");
    }

    public Furniture(int col, int row, String clueText) {
        super(col * TileMap.TILE_SIZE, row * TileMap.TILE_SIZE,
                TileMap.TILE_SIZE, TileMap.TILE_SIZE);
        if (clueText == null || clueText.trim().isEmpty()) {
            throw new IllegalArgumentException("Clue text cannot be empty.");
        }
        this.name = "clue paper";
        this.solid = false;
        this.hideable = false;
        this.description = "";
        this.clueText = clueText;
        puzzlePaperImage = AssetLoader.load("images/puzzle/paper.png");
    }

    public Furniture(int col, int row, int fuseNumber) {
        super(col * TileMap.TILE_SIZE, row * TileMap.TILE_SIZE,
                TileMap.TILE_SIZE, TileMap.TILE_SIZE);
        if (fuseNumber < 1 || fuseNumber > GeneratorPuzzle.FUSE_COUNT) {
            throw new IllegalArgumentException("Unknown fuse number: " + fuseNumber);
        }
        this.name = "fuse " + fuseNumber;
        this.solid = false;
        this.hideable = false;
        this.description = "A fuse for the generator.";
        this.fuseNumber = fuseNumber;
        hiddenFuseRevealed = true;
        fuseImage = AssetLoader.load("images/items/fuse.png");
    }

    public Furniture(String spriteFile, int col, int row, int widthInTiles,
                     int heightInTiles, String description, int hiddenFuseNumber) {
        this(spriteFile, col, row, widthInTiles, heightInTiles, true, false,
                description);
        if (hiddenFuseNumber < 1 || hiddenFuseNumber > GeneratorPuzzle.FUSE_COUNT) {
            throw new IllegalArgumentException(
                    "Unknown hidden fuse number: " + hiddenFuseNumber);
        }
        this.fuseNumber = hiddenFuseNumber;
        hiddenFuseContainer = true;
        fuseImage = AssetLoader.load("images/items/fuse.png");
        if ("container.png".equals(spriteFile)) {
            setSprite(AssetLoader.load("images/items/container.png"));
        }
    }

    public Furniture(int x, int y, String droppedItemType, String droppedDoorId) {
        this(x, y, droppedItemType, droppedDoorId, 0);
    }

    public Furniture(int x, int y, String droppedItemType, String droppedDoorId,
                     int droppedFuseNumber) {
        super(x, y, "key".equals(droppedItemType) ? 24 : TileMap.TILE_SIZE,
                "key".equals(droppedItemType) ? 24 : TileMap.TILE_SIZE);
        if (!"flashlight".equals(droppedItemType)
                && !"baseball_bat".equals(droppedItemType)
                && !"key".equals(droppedItemType)
                && !"fuse".equals(droppedItemType)
                || "key".equals(droppedItemType) != (droppedDoorId != null)
                || "fuse".equals(droppedItemType)
                        && (droppedFuseNumber < 1
                                || droppedFuseNumber > GeneratorPuzzle.FUSE_COUNT)) {
            throw new IllegalArgumentException("Invalid dropped item.");
        }
        this.name = droppedItemType;
        this.solid = false;
        this.hideable = false;
        this.description = "";
        this.droppedItemType = droppedItemType;
        this.droppedDoorId = droppedDoorId;
        this.droppedFuseNumber = droppedFuseNumber;
        if (!"fuse".equals(droppedItemType)) {
            String imageFile = "key".equals(droppedItemType) ? "bedroom_key.png"
                    : droppedItemType + ".png";
            setSprite(AssetLoader.load("images/items/" + imageFile));
        } else {
            fuseImage = AssetLoader.load("images/items/fuse.png");
        }
        if (!"key".equals(droppedItemType)) {
            int spriteSize = TileMap.TILE_SIZE * 2 / 3;
            setSpriteBox(spriteSize, spriteSize,
                    (getWidth() - spriteSize) / 2, (getHeight() - spriteSize) / 2);
        }
    }

    public boolean isSolid() {
        return solid && !flashlightCollected && !baseballBatCollected
                && !flashlightPickup && !baseballBatPickup && !isPuzzleNote()
                && !isDroppedItem();
    }
    public boolean isHideable() { return hideable; }
    public boolean hasKey() { return keyDoorId != null; }
    public boolean hasRevealedKey() { return keyDoorId != null && keyRevealed; }
    public String getKeyHint() { return keyHint; }
    public String getKeyDoorId() { return keyDoorId; }
    public boolean isFlashlightCollected() { return flashlightCollected; }
    public boolean isBaseballBatCollected() { return baseballBatCollected; }
    public boolean isDroppedItem() { return droppedItemType != null; }
    public boolean isDroppedItemAvailable() {
        return isDroppedItem() && !droppedItemCollected;
    }
    public String getDroppedItemType() { return droppedItemType; }
    public String getDroppedDoorId() { return droppedDoorId; }
    public int getDroppedFuseNumber() { return droppedFuseNumber; }
    public boolean isDroppedFuse() {
        return isDroppedItemAvailable() && "fuse".equals(droppedItemType);
    }
    public boolean isPuzzleNote() {
        return shapeGuide || puzzleShape != null || clueText != null;
    }
    public boolean isShapeGuide() { return shapeGuide; }
    public boolean isTabletopClock() { return tabletopClock; }
    public boolean isScratchedPaper() { return puzzleShape != null; }
    public boolean isTextClue() { return clueText != null; }
    public boolean isFusePickup() {
        return fuseNumber != 0 && hiddenFuseRevealed && !fuseCollected;
    }
    public boolean hasHiddenFuse() {
        return fuseNumber != 0 && !hiddenFuseRevealed && !fuseCollected;
    }
    public boolean revealHiddenFuse() {
        if (!hasHiddenFuse()) {
            return false;
        }
        hiddenFuseRevealed = true;
        return true;
    }
    public int getFuseNumber() { return fuseNumber; }
    public boolean isFuseCollected() { return fuseCollected; }
    public boolean isHiddenFuseRevealed() { return hiddenFuseRevealed; }
    public boolean isGenerator() { return generator; }
    public void setGenerator() { generator = true; }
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
        if (clueText != null) {
            return clueText;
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
        restoreSavedState(savedKeyDoorId, savedKeyRevealed, savedFlashlightCollected,
                savedBaseballCollected, savedPuzzleDiscovered, false, false);
    }

    public void restoreSavedState(String savedKeyDoorId, boolean savedKeyRevealed,
                                  boolean savedFlashlightCollected,
                                  boolean savedBaseballCollected,
                                  boolean savedPuzzleDiscovered,
                                  boolean savedFuseCollected) {
        restoreSavedState(savedKeyDoorId, savedKeyRevealed, savedFlashlightCollected,
                savedBaseballCollected, savedPuzzleDiscovered, savedFuseCollected, false);
    }

    public void restoreSavedState(String savedKeyDoorId, boolean savedKeyRevealed,
                                  boolean savedFlashlightCollected,
                                  boolean savedBaseballCollected,
                                  boolean savedPuzzleDiscovered,
                                  boolean savedFuseCollected,
                                  boolean savedHiddenFuseRevealed) {
        if ((savedKeyDoorId != null && !savedKeyDoorId.equals(keyDoorId))
                || (savedKeyRevealed && savedKeyDoorId == null)
                || (savedFlashlightCollected && !flashlightPickup)
                || (savedBaseballCollected && !baseballBatPickup)
                || (savedPuzzleDiscovered && !isPuzzleNote())
                || (savedFuseCollected && fuseNumber == 0)
                || (savedHiddenFuseRevealed && fuseNumber == 0)) {
            throw new IllegalArgumentException("Saved furniture state does not match the room.");
        }
        keyDoorId = savedKeyDoorId;
        keyRevealed = savedKeyRevealed;
        flashlightCollected = savedFlashlightCollected;
        baseballBatCollected = savedBaseballCollected;
        puzzleDiscovered = savedPuzzleDiscovered;
        fuseCollected = savedFuseCollected;
        hiddenFuseRevealed = savedHiddenFuseRevealed;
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

    public int takeFuse() {
        if (!isFusePickup()) {
            return 0;
        }
        fuseCollected = true;
        return fuseNumber;
    }

    public void restoreFuseState(boolean revealed, boolean collected) {
        if (fuseNumber == 0 || collected && !revealed) {
            throw new IllegalArgumentException("Saved hidden fuse state is inconsistent.");
        }
        hiddenFuseRevealed = revealed;
        fuseCollected = collected;
    }

    public int takeDroppedFuseNumber() {
        if (!isDroppedItemAvailable() || !"fuse".equals(droppedItemType)) {
            return 0;
        }
        droppedItemCollected = true;
        return droppedFuseNumber;
    }

    public Rectangle getKeyBounds() {
        int size = 24;
        if (keyBelow) {
            return new Rectangle(
                    getX() + (getWidth() - size) / 2,
                    getY() + getHeight() + 4, size, size);
        }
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

    public String takeDroppedKeyDoorId() {
        if (!isDroppedItemAvailable() || !"key".equals(droppedItemType)) {
            return null;
        }
        droppedItemCollected = true;
        return droppedDoorId;
    }

    public boolean takeFlashlight() {
        if (!hasAvailableFlashlight()) {
            return false;
        }
        if (isDroppedItem()) {
            droppedItemCollected = true;
            return true;
        }
        flashlightCollected = true;
        return true;
    }

    public boolean hasAvailableFlashlight() {
        return (isDroppedItemAvailable() && "flashlight".equals(droppedItemType))
                || (flashlightPickup && !flashlightCollected);
    }

    public boolean hasAvailableBaseballBat() {
        return (isDroppedItemAvailable() && "baseball_bat".equals(droppedItemType))
                || (baseballBatPickup && !baseballBatCollected);
    }

    public boolean takeBaseballBat() {
        if (!hasAvailableBaseballBat()) {
            return false;
        }
        if (isDroppedItem()) {
            droppedItemCollected = true;
            return true;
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
        if (flashlightCollected || baseballBatCollected || droppedItemCollected
                || (fuseCollected && !hiddenFuseContainer)) {
            return;
        }
        if (isFusePickup() || "fuse".equals(droppedItemType)) {
            if ("fuse".equals(droppedItemType)) {
                drawFuse(g);
                return;
            }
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
            g.setFont(GameFont.get(Font.PLAIN, 11));
            g.drawString(name, getX() + 4, getY() + 16);
        }
        drawRevealedKey(g);
        if (isFusePickup()) {
            drawFuse(g);
        }
    }

    private void drawPuzzleNote(Graphics2D g) {
        int imageSize = 48;
        int imageX = getX() + (getWidth() - imageSize) / 2;
        int imageY = getY() + (getHeight() - imageSize) / 2;
        if (puzzlePaperImage != null) {
            g.drawImage(puzzlePaperImage, imageX, imageY, imageSize, imageSize, null);
        } else {
            g.setColor(new Color(0, 0, 0, 90));
            g.fillRect(getX() + 2, getY() + 2, getWidth() - 4, getHeight() - 4);
            g.setColor(new Color(239, 230, 202));
            g.fillRect(getX() + 1, getY() + 1, getWidth() - 4, getHeight() - 4);
            g.setColor(new Color(92, 72, 54));
            g.drawRect(getX() + 1, getY() + 1, getWidth() - 4, getHeight() - 4);
        }

        int centerX = getX() + getWidth() / 2;
        int centerY = getY() + getHeight() / 2;
        if (shapeGuide) {
            g.setColor(new Color(92, 72, 54));
            for (int i = 0; i < PUZZLE_SHAPE_SEQUENCE.length; i++) {
                int shapeX = getX() + 5 + i * 6;
                drawPuzzleShape(g, PUZZLE_SHAPE_SEQUENCE[i], shapeX, centerY, 2);
                if (i < PUZZLE_SHAPE_SEQUENCE.length - 1) {
                    g.drawLine(shapeX + 2, centerY, shapeX + 4, centerY);
                }
            }
        } else if (puzzleShape != null) {
            g.setColor(new Color(114, 43, 42));
            drawPuzzleShape(g, puzzleShape, centerX - 6, centerY, 4);
            g.setFont(GameFont.get(Font.BOLD, 7));
            g.drawString("=", centerX + 1, centerY + 3);
            g.drawString(Integer.toString(puzzleNumber), centerX + 8, centerY + 3);
        } else {
            g.setColor(new Color(92, 72, 54));
            g.setFont(GameFont.get(Font.BOLD, 7));
            String label = "CLUE";
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(label, centerX - metrics.stringWidth(label) / 2,
                    centerY + 3);
        }
        if (puzzleDiscovered) {
            g.setColor(new Color(80, 120, 74));
            g.fillRect(getX() + getWidth() - 7, getY() + 3, 5, 5);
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
