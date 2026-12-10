import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;

// OOP - INHERITANCE: Player IS-A GameObject.
public class Player extends GameObject {

    // The four directions the player can face (just numbers with names).
    public static final int UP = 0;
    public static final int DOWN = 1;
    public static final int LEFT = 2;
    public static final int RIGHT = 3;
    public static final double MAX_STAMINA = 100.0;
    public static final int INVENTORY_CAPACITY = 4;

    private static final double STAMINA_DRAIN_PER_FRAME = 0.35;
    private static final double STAMINA_RECOVERY_PER_FRAME = 0.2;
    private static final int ACTION_ANIMATION_FRAMES = 18;

    private enum ActionAnimation {
        NONE, BAT_SWING, KEY_POINT
    }

    public static final class InventoryItem {
        private final String doorId;
        private final boolean flashlight;
        private final boolean baseballBat;
        private final int fuseNumber;

        private InventoryItem(String doorId, boolean flashlight, boolean baseballBat,
                              int fuseNumber) {
            this.doorId = doorId;
            this.flashlight = flashlight;
            this.baseballBat = baseballBat;
            this.fuseNumber = fuseNumber;
        }

        public boolean isFlashlight() { return flashlight; }
        public boolean isBaseballBat() { return baseballBat; }
        public boolean isDoorKey() { return doorId != null; }
        public boolean isFuse() { return fuseNumber != 0; }
        public String getDoorId() { return doorId; }
        public int getFuseNumber() { return fuseNumber; }
        public String getDisplayName() {
            return flashlight ? "Flashlight"
                    : baseballBat ? "Baseball bat"
                    : isFuse() ? "Fuse " + fuseNumber
                    : doorId.replace('_', ' ');
        }
    }

    // OOP - ENCAPSULATION: private data, changed only through this class's methods.
    private int walkSpeed = 1;
    private int runSpeed = 2;
    private boolean running = false;   // Phase 4: running will make noise
    private double stamina = MAX_STAMINA;
    private boolean staminaExhausted;
    private int health = 3;            // shown as hearts in the HUD
    private int facing = DOWN;         // which way the player is looking

    // Idle and walking frames for each direction.
    private Image upImage;
    private Image downImage;
    private Image leftImage;
    private Image rightImage;
    private Image[] upWalkFrames;
    private Image[] downWalkFrames;
    private Image[] leftWalkFrames;
    private Image[] rightWalkFrames;
    private boolean wasWalking;
    private int walkFrame;
    private int walkAnimationTimer;
    private ActionAnimation actionAnimation = ActionAnimation.NONE;
    private int actionAnimationFrame;
    private int actionFacing = DOWN;

    private KeyHandler keys;
    private TileMap map;                                                  // current level's map
    private ArrayList<Furniture> furniture = new ArrayList<Furniture>();   // current level's furniture
    private ArrayList<Door> doors = new ArrayList<Door>();
    private ArrayList<InventoryItem> inventory = new ArrayList<InventoryItem>();
    private int selectedInventorySlot;
    private Image keyImage;
    private Image flashlightImage;
    private Image baseballBatImage;
    private boolean hasFlashlight;
    private boolean flashlightOn;
    private boolean searchedFurniture;
    private String gender = "male";

    private String message = "";
    private int messageTimer = 0;      // frames left before the message disappears
    private String foundDoorKey;
    private int foundFuseNumber;

    public Player(KeyHandler keys) {
        super(0, 0, 28, 24);                 // hitbox = the feet area only (width 28, height 24)
        setCharacterSprite();                // the big picture is drawn around the hitbox
        this.keys = keys;
        loadCharacterSprites();
        keyImage = AssetLoader.load("images/items/bedroom_key.png");
        flashlightImage = AssetLoader.load("images/items/flashlight.png");
        baseballBatImage = AssetLoader.load("images/items/baseball_bat.png");
        setFacing(DOWN);
    }

    public String getGender() { return gender; }

    public void setGender(String gender) {
        if (!"male".equals(gender) && !"female".equals(gender)) {
            throw new IllegalArgumentException("Unknown character gender: " + gender);
        }
        this.gender = gender;
        loadCharacterSprites();
        setCharacterSprite();
        setFacing(facing);
    }

    private void loadCharacterSprites() {
        String folder = "images/player/" + gender + "/";
        if ("female".equals(gender)) {
            folder += "girl_sprite_pack/";
            Image idleImage = AssetLoader.load(folder + "idle/idle.png");
            upImage = idleImage;
            downImage = idleImage;
            leftImage = idleImage;
            rightImage = idleImage;
            upWalkFrames = new Image[] {
                    AssetLoader.load(folder + "back/back_01.png"),
                    AssetLoader.load(folder + "back/back_02.png"),
                    AssetLoader.load(folder + "back/back_03.png"),
                    AssetLoader.load(folder + "back/back_04.png")
            };
            downWalkFrames = new Image[] {
                    AssetLoader.load(folder + "front/front_01.png"),
                    AssetLoader.load(folder + "front/front_02.png"),
                    AssetLoader.load(folder + "front/front_03.png"),
                    AssetLoader.load(folder + "front/front_04.png")
            };
            leftWalkFrames = new Image[] {
                    AssetLoader.load(folder + "left/left_01.png"),
                    AssetLoader.load(folder + "left/left_02.png"),
                    AssetLoader.load(folder + "left/left_03.png"),
                    AssetLoader.load(folder + "left/left_04.png")
            };
            rightWalkFrames = new Image[] {
                    AssetLoader.load(folder + "right/right_01.png"),
                    AssetLoader.load(folder + "right/right_02.png"),
                    AssetLoader.load(folder + "right/right_03.png"),
                    AssetLoader.load(folder + "right/right_04.png")
            };
            return;
        }

        folder += "boy_sprite_pack/";
        Image idleImage = AssetLoader.load(folder + "idle/idle.png");
        upImage = idleImage;
        downImage = idleImage;
        leftImage = idleImage;
        rightImage = idleImage;
        upWalkFrames = new Image[] {
                AssetLoader.load(folder + "back/back_01.png"),
                AssetLoader.load(folder + "back/back_02.png"),
                AssetLoader.load(folder + "back/back_03.png"),
                AssetLoader.load(folder + "back/back_04.png")
        };
        downWalkFrames = new Image[] {
                AssetLoader.load(folder + "front/front_01.png"),
                AssetLoader.load(folder + "front/front_02.png"),
                AssetLoader.load(folder + "front/front_03.png"),
                AssetLoader.load(folder + "front/front_04.png")
        };
        leftWalkFrames = new Image[] {
                AssetLoader.load(folder + "left/left_01.png"),
                AssetLoader.load(folder + "left/left_02.png"),
                AssetLoader.load(folder + "left/left_03.png"),
                AssetLoader.load(folder + "left/left_04.png")
        };
        rightWalkFrames = new Image[] {
                AssetLoader.load(folder + "right/right_01.png"),
                AssetLoader.load(folder + "right/right_02.png"),
                AssetLoader.load(folder + "right/right_03.png"),
                AssetLoader.load(folder + "right/right_04.png")
        };
    }

    // Changes the direction AND swaps the picture to match.
    // If a picture is missing it becomes null, so the placeholder is drawn instead.
    private void setFacing(int direction) {
        facing = direction;
        if (direction == UP) {
            setSprite(upImage);
        } else if (direction == DOWN) {
            setSprite(downImage);
        } else if (direction == LEFT) {
            setSprite(leftImage);
        } else {
            setSprite(rightImage);
        }
    }

    // Called every time the player enters a room.
    // (col, row) is the tile to stand on, facingDirection is where the player looks.
    public void enterRoom(Room room, int col, int row, int facingDirection) {
        map = room.getMap();
        furniture = room.getFurniture();
        doors = room.getDoors();
        int t = TileMap.TILE_SIZE;
        setX(col * t + (t - getWidth()) / 2);   // center on the tile
        setY(row * t + (t - getHeight()) / 2);
        setFacing(facingDirection);
        message = "";
        messageTimer = 0;
        foundDoorKey = null;
        actionAnimation = ActionAnimation.NONE;
        actionAnimationFrame = 0;
    }

    public void resetInventory() {
        inventory.clear();
        selectedInventorySlot = 0;
        hasFlashlight = false;
        flashlightOn = false;
        actionAnimation = ActionAnimation.NONE;
        actionAnimationFrame = 0;
    }

    public void resetStamina() {
        stamina = MAX_STAMINA;
        staminaExhausted = false;
    }

    public void resetHealth() {
        health = 3;
    }

    public void loseHeart() {
        health = Math.max(0, health - 1);
    }

    // OOP - POLYMORPHISM: the player's own version of update()
    public void update() {
        searchedFurniture = false;
        if (actionAnimation != ActionAnimation.NONE
                && ++actionAnimationFrame >= ACTION_ANIMATION_FRAMES) {
            actionAnimation = ActionAnimation.NONE;
            actionAnimationFrame = 0;
        }

        if (!keys.run) {
            staminaExhausted = false;
        }
        boolean hasMovementInput = keys.up || keys.down || keys.left || keys.right;
        running = keys.run && hasMovementInput && !staminaExhausted && stamina > 0;
        if (running) {
            stamina = Math.max(0, stamina - STAMINA_DRAIN_PER_FRAME);
            if (stamina == 0) {
                staminaExhausted = true;
            }
        } else {
            stamina = Math.min(MAX_STAMINA, stamina + STAMINA_RECOVERY_PER_FRAME);
        }
        int speed = running ? runSpeed : walkSpeed;

        int dx = 0;
        int dy = 0;
        if (keys.up)    dy -= speed;
        if (keys.down)  dy += speed;
        if (keys.left)  dx -= speed;
        if (keys.right) dx += speed;

        // Face the direction of the keys. The player turns even if a wall blocks the move.
        // Up/down is checked first, left/right second, so on a diagonal the player faces sideways.
        if (keys.up)    setFacing(UP);
        if (keys.down)  setFacing(DOWN);
        if (keys.left)  setFacing(LEFT);
        if (keys.right) setFacing(RIGHT);

        // One axis at a time, so the player can slide along walls
        int previousX = getX();
        int previousY = getY();
        tryMove(dx, 0);
        tryMove(0, dy);
        updateWalkingAnimation(getX() != previousX || getY() != previousY);

        if (keys.interactPressed) {
            keys.interactPressed = false;   // use each key press only once
            interactWithNearestFurniture();
        }

        if (messageTimer > 0) {
            messageTimer--;
            if (messageTimer == 0) {
                message = "";
            }
        }
    }

    private void tryMove(int dx, int dy) {
        Rectangle next = new Rectangle(getX() + dx, getY() + dy, getWidth(), getHeight());
        if (!isBlocked(next)) {
            setX(getX() + dx);
            setY(getY() + dy);
        }
    }

    private void updateWalkingAnimation(boolean moving) {
        if (!moving) {
            wasWalking = false;
            walkFrame = 0;
            walkAnimationTimer = 0;
            setFacing(facing);
            return;
        }

        if (!wasWalking) {
            walkFrame = 0;
            walkAnimationTimer = 0;
        } else if (++walkAnimationTimer >= (running ? 4 : 7)) {
            walkFrame = (walkFrame + 1) % getWalkFrames().length;
            walkAnimationTimer = 0;
        }
        wasWalking = true;

        Image[] frames = getWalkFrames();
        walkFrame %= frames.length;
        Image frame = frames[walkFrame];
        setSprite(frame == null ? getIdleImage() : frame);
    }

    private Image[] getWalkFrames() {
        if (facing == UP) return upWalkFrames;
        if (facing == DOWN) return downWalkFrames;
        if (facing == LEFT) return leftWalkFrames;
        return rightWalkFrames;
    }

    private Image getIdleImage() {
        if (facing == UP) return upImage;
        if (facing == DOWN) return downImage;
        if (facing == LEFT) return leftImage;
        return rightImage;
    }

    // ALGORITHM: collision detection (walls first, then every solid furniture).
    private boolean isBlocked(Rectangle next) {
        if (map.collidesWithWall(next)) {
            return true;
        }
        for (Furniture f : furniture) {
            if (f.isSolid() && next.intersects(f.getBounds())) {
                return true;
            }
        }
        for (Door door : doors) {
            if (door.isLocked() && next.intersects(door.getBounds())) {
                return true;
            }
        }
        return false;
    }

    // ALGORITHM: LINEAR SEARCH through the ArrayList for the closest furniture in reach.
        // ALGORITHM: LINEAR SEARCH through the ArrayList for the closest furniture in reach.
    // Returns null if nothing is close enough. (GamePanel uses this to show the "E" icon.)
    public Furniture findNearestFurniture() {
        Rectangle reach = new Rectangle(getX() - 14, getY() - 14, getWidth() + 28, getHeight() + 28);
        Furniture nearest = null;
        double nearestDistance = 99999;

        for (Furniture f : furniture) {
            if ((f.isSolid() || f.isTabletopClock() || f.isDroppedItemAvailable()
                    || f.hasAvailableFlashlight() || f.hasAvailableBaseballBat()
                    || f.isFusePickup())
                    && reach.intersects(f.getBounds())) {
                double distance = Math.hypot(f.getX() + f.getWidth() / 2 - getX(),
                                             f.getY() + f.getHeight() / 2 - getY());
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = f;
                }
            }
        }
        return nearest;
    }

    public Furniture findNearestKey() {
        Rectangle bounds = getBounds();
        Furniture nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (Furniture f : furniture) {
            if (f.isKeyTouching(bounds)
                    || f.isDroppedItemAvailable()
                            && "key".equals(f.getDroppedItemType())
                            && bounds.intersects(f.getBounds())) {
                Rectangle keyBounds = f.isDroppedItem() ? f.getBounds() : f.getKeyBounds();
                double distance = Math.hypot(keyBounds.getCenterX() - bounds.getCenterX(),
                                             keyBounds.getCenterY() - bounds.getCenterY());
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = f;
                }
            }
        }
        return nearest;
    }

    // Pressing E picks up a touched key, reveals a hidden key, or interacts with furniture.
    private void interactWithNearestFurniture() {
        Furniture key = findNearestKey();
        if (key != null) {
            if (!hasInventorySpace()) {
                showMessage("Inventory full. Free a slot to pick up the key.");
                return;
            }
            foundDoorKey = key.isDroppedItem()
                    ? key.takeDroppedKeyDoorId() : key.takeKeyDoorId();
            if (key.isDroppedItem()) {
                furniture.remove(key);
            }
            showMessage("You picked up a key for " + foundDoorKey.replace('_', ' ') + ".");
            return;
        }

        Furniture nearest = findNearestFurniture();
        if (nearest != null) {
            if (nearest.hasHiddenFuse()) {
                nearest.revealHiddenFuse();
                searchedFurniture = true;
                showMessage("A fuse was hidden inside. Move over it and press E to grab it.");
                return;
            }
            if (nearest.isFusePickup() || nearest.isDroppedFuse()) {
                if (!hasInventorySpace()) {
                    showMessage("Inventory full. Free a slot to pick up the fuse.");
                    return;
                }
                int fuseNumber = nearest.isDroppedFuse()
                        ? nearest.takeDroppedFuseNumber() : nearest.takeFuse();
                if (fuseNumber == 0) {
                    throw new IllegalStateException("Available fuse could not be collected.");
                }
                if (nearest.isDroppedItem()) {
                    furniture.remove(nearest);
                }
                foundFuseNumber = fuseNumber;
                inventory.add(new InventoryItem(null, false, false, fuseNumber));
                showMessage("Fuse " + fuseNumber + " added to your inventory.");
                return;
            }
            if (nearest.hasAvailableFlashlight()) {
                if (!hasInventorySpace()) {
                    showMessage("Inventory full. Free a slot to pick up the flashlight.");
                    return;
                }
                if (!nearest.takeFlashlight()) {
                    throw new IllegalStateException("Available flashlight could not be collected.");
                }
                if (nearest.isDroppedItem()) {
                    furniture.remove(nearest);
                }
                hasFlashlight = true;
                flashlightOn = true;
                inventory.add(new InventoryItem(null, true, false, 0));
                showMessage("You picked up the flashlight! Press F to toggle it.");
                return;
            }
            if (nearest.hasAvailableBaseballBat()) {
                if (!hasInventorySpace()) {
                    showMessage("Inventory full. Free a slot to pick up the baseball bat.");
                    return;
                }
                if (!nearest.takeBaseballBat()) {
                    throw new IllegalStateException("Available baseball bat could not be collected.");
                }
                if (nearest.isDroppedItem()) {
                    furniture.remove(nearest);
                }
                int slot = inventory.size() + 1;
                inventory.add(new InventoryItem(null, false, true, 0));
                showMessage("Bat added to slot " + slot + ". Select it and press E to swing.");
                return;
            }
            if (nearest.hasKey()) {
                searchedFurniture = true;
                if (nearest.revealKey()) {
                    showMessage("A key appeared beside it. Move over and press E to pick it up.");
                } else {
                    showMessage("The key is beside it. Move over and press E to pick it up.");
                }
            } else {
                showMessage(nearest.interact());
            }
        }
    }

    public boolean consumeSearchedFurniture() {
        boolean result = searchedFurniture;
        searchedFurniture = false;
        return result;
    }

    public void showMessage(String text) {
        showMessage(text, 150);
    }

    public void showMessage(String text, int durationFrames) {
        message = text;
        messageTimer = durationFrames;
    }

    public String consumeFoundDoorKey() {
        String result = foundDoorKey;
        foundDoorKey = null;
        return result;
    }

    public int consumeFoundFuseNumber() {
        int result = foundFuseNumber;
        foundFuseNumber = 0;
        return result;
    }

    public boolean addDoorKey(String doorId) {
        if (doorId == null) {
            return false;
        }
        if (hasDoorKey(doorId)) {
            return true;
        }
        if (!hasInventorySpace()) {
            return false;
        }
        inventory.add(new InventoryItem(doorId, false, false, 0));
        return true;
    }

    public boolean hasDoorKey(String doorId) {
        for (InventoryItem item : inventory) {
            if (item.isDoorKey() && item.getDoorId().equals(doorId)) {
                return true;
            }
        }
        return false;
    }

    public void consumeDoorKey(String doorId) {
        for (int i = 0; i < inventory.size(); i++) {
            InventoryItem item = inventory.get(i);
            if (item.isDoorKey() && item.getDoorId().equals(doorId)) {
                inventory.remove(i);
                if (i < selectedInventorySlot) {
                    selectedInventorySlot--;
                }
                return;
            }
        }
    }

    public boolean consumeFuse(int fuseNumber) {
        for (int i = 0; i < inventory.size(); i++) {
            InventoryItem item = inventory.get(i);
            if (item.isFuse() && item.getFuseNumber() == fuseNumber) {
                inventory.remove(i);
                if (i < selectedInventorySlot) {
                    selectedInventorySlot--;
                }
                return true;
            }
        }
        return false;
    }

    public boolean hasInventorySpace() { return inventory.size() < INVENTORY_CAPACITY; }

    public Furniture dropSelectedItem() {
        InventoryItem item = getSelectedInventoryItem();
        if (item == null) {
            showMessage("Select an item to drop.");
            return null;
        }

        int itemSize = item.isDoorKey() ? 24 : TileMap.TILE_SIZE;
        Rectangle droppedBounds = getDropBounds(itemSize);
        if (map.collidesWithWall(droppedBounds) || droppedBounds.intersects(getBounds())) {
            showMessage("There is no room to drop the item here.");
            return null;
        }
        for (Furniture itemInRoom : furniture) {
            if (itemInRoom.isSolid() && droppedBounds.intersects(itemInRoom.getBounds())) {
                showMessage("There is no room to drop the item here.");
                return null;
            }
        }
        for (Door door : doors) {
            if (door.isLocked() && droppedBounds.intersects(door.getBounds())) {
                showMessage("There is no room to drop the item here.");
                return null;
            }
        }

        String itemType = item.isFlashlight() ? "flashlight"
                : item.isBaseballBat() ? "baseball_bat"
                : item.isFuse() ? "fuse" : "key";
        Furniture dropped = new Furniture(droppedBounds.x, droppedBounds.y, itemType,
                item.isDoorKey() ? item.getDoorId() : null,
                item.isFuse() ? item.getFuseNumber() : 0);
        inventory.remove(selectedInventorySlot);
        if (item.isFlashlight()) {
            hasFlashlight = false;
            flashlightOn = false;
        }
        showMessage("Dropped " + item.getDisplayName()
                + ". Touch it and press E to pick it up.");
        return dropped;
    }

    private Rectangle getDropBounds(int itemSize) {
        int centerX = getX() + getWidth() / 2;
        int centerY = getY() + getHeight() / 2;
        int distance = itemSize / 2 + (facing == LEFT || facing == RIGHT
                ? getWidth() / 2 : getHeight() / 2) + 2;
        if (facing == UP) {
            centerY -= distance;
        } else if (facing == DOWN) {
            centerY += distance;
        } else if (facing == LEFT) {
            centerX -= distance;
        } else {
            centerX += distance;
        }
        return new Rectangle(centerX - itemSize / 2, centerY - itemSize / 2,
                itemSize, itemSize);
    }

    public void playBatSwing() {
        startActionAnimation(ActionAnimation.BAT_SWING, facing);
    }

    public void playKeyPoint(int direction) {
        startActionAnimation(ActionAnimation.KEY_POINT, direction);
    }

    private void startActionAnimation(ActionAnimation animation, int direction) {
        if (direction < UP || direction > RIGHT) {
            throw new IllegalArgumentException("Unknown action direction: " + direction);
        }
        actionAnimation = animation;
        actionAnimationFrame = 0;
        actionFacing = direction;
    }

    private void drawActionAnimation(Graphics2D graphics) {
        if (actionAnimation == ActionAnimation.NONE) {
            return;
        }

        Graphics2D g = (Graphics2D) graphics.create();
        double progress = actionAnimationFrame / (double) ACTION_ANIMATION_FRAMES;
        double centerX = getX() + getWidth() / 2.0;
        double centerY = getY() + getHeight() / 2.0;
        double directionAngle = actionFacing == UP ? 0
                : actionFacing == DOWN ? Math.PI
                : actionFacing == LEFT ? -Math.PI / 2 : Math.PI / 2;

        if (actionAnimation == ActionAnimation.BAT_SWING) {
            drawBatSwing(g, centerX, centerY, directionAngle, progress);
        } else {
            drawKeyPoint(g, centerX, centerY, directionAngle, progress);
        }
        g.dispose();
    }

    private void drawBatSwing(Graphics2D g, double centerX, double centerY,
                              double directionAngle, double progress) {
        double swingAngle = directionAngle - 1.15 + progress * 2.3;
        AffineTransform original = g.getTransform();
        g.translate(centerX, centerY);
        g.rotate(swingAngle);

        Polygon barrel = new Polygon(
                new int[] { -5, -7, -5, 5, 7, 5 },
                new int[] { -39, -25, -12, -12, -25, -39 }, 6);
        g.setColor(new Color(126, 78, 47));
        g.fillPolygon(barrel);
        g.setColor(new Color(191, 133, 82));
        g.fillRect(-2, -35, 3, 18);
        g.setColor(new Color(76, 48, 37));
        g.fillRoundRect(-3, -13, 6, 20, 2, 2);
        g.setColor(new Color(216, 190, 143));
        g.drawLine(-2, -8, 2, -6);
        g.setTransform(original);
    }

    private void drawKeyPoint(Graphics2D g, double centerX, double centerY,
                              double directionAngle, double progress) {
        double distance = 10 + 15 * Math.sin(progress * Math.PI);
        double x = centerX + Math.sin(directionAngle) * distance;
        double y = centerY - Math.cos(directionAngle) * distance;
        AffineTransform original = g.getTransform();
        g.translate(x, y);
        g.rotate(directionAngle + Math.PI);
        g.drawImage(keyImage, -12, -12, 24, 24, null);
        g.setTransform(original);
    }

    public ArrayList<InventoryItem> getInventoryItems() {
        return new ArrayList<InventoryItem>(inventory);
    }
    public InventoryItem getSelectedInventoryItem() {
        return selectedInventorySlot < inventory.size() ? inventory.get(selectedInventorySlot) : null;
    }
    public int getSelectedInventorySlot() { return selectedInventorySlot; }
    public void selectInventorySlot(int slot) {
        if (slot < 0 || slot >= INVENTORY_CAPACITY) {
            return;
        }
        selectedInventorySlot = slot;
        InventoryItem item = getSelectedInventoryItem();
        if (item == null) {
            showMessage("Inventory slot " + (slot + 1) + " is empty.");
        } else {
            showMessage("Selected " + item.getDisplayName() + ".");
        }
    }
    public Image getKeyImage() { return keyImage; }
    public Image getFlashlightImage() { return flashlightImage; }
    public Image getBaseballBatImage() { return baseballBatImage; }
    public boolean hasFlashlight() { return hasFlashlight; }
    public boolean isFlashlightOn() { return flashlightOn; }

    public boolean toggleFlashlight() {
        if (!hasFlashlight) {
            return false;
        }
        flashlightOn = !flashlightOn;
        return true;
    }

    public String getMessage() { return message; }
    public boolean isRunning() { return running; }
    public double getStamina() { return stamina; }
    public int getHealth() { return health; }
    public int getFacing() { return facing; }
    public void setFacingDirection(int direction) {
        if (direction < UP || direction > RIGHT) {
            throw new IllegalArgumentException("Unknown player facing direction: " + direction);
        }
        setFacing(direction);
    }

    public ArrayList<String> getInventorySaveData() {
        ArrayList<String> items = new ArrayList<String>();
        for (InventoryItem item : inventory) {
            if (item.isFlashlight()) {
                items.add("flashlight");
            } else if (item.isBaseballBat()) {
                items.add("baseball_bat");
            } else if (item.isFuse()) {
                items.add("fuse:" + item.getFuseNumber());
            } else {
                items.add("key:" + item.getDoorId());
            }
        }
        return items;
    }

    public void restoreSavedState(ArrayList<String> savedItems, int selectedSlot,
                                  double savedStamina, int savedHealth, int savedFacing,
                                  int savedX, int savedY, boolean savedFlashlightOn) {
        if (savedItems.size() > INVENTORY_CAPACITY
                || selectedSlot < 0 || selectedSlot >= INVENTORY_CAPACITY
                || savedStamina < 0 || savedStamina > MAX_STAMINA
                || savedHealth < 0 || savedHealth > 3
                || savedFacing < UP || savedFacing > RIGHT
                || savedX < 0 || savedY < 0) {
            throw new IllegalArgumentException("Saved player state is out of range.");
        }

        ArrayList<InventoryItem> restoredItems = new ArrayList<InventoryItem>();
        boolean restoredFlashlight = false;
        for (String savedItem : savedItems) {
            if ("flashlight".equals(savedItem)) {
                if (restoredFlashlight) {
                    throw new IllegalArgumentException("Saved inventory has duplicate flashlights.");
                }
                restoredFlashlight = true;
                restoredItems.add(new InventoryItem(null, true, false, 0));
            } else if ("baseball_bat".equals(savedItem)) {
                restoredItems.add(new InventoryItem(null, false, true, 0));
            } else if (savedItem.startsWith("fuse:")
                    && savedItem.length() > 5) {
                int fuseNumber;
                try {
                    fuseNumber = Integer.parseInt(savedItem.substring(5));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Saved inventory contains an invalid fuse.", e);
                }
                if (fuseNumber < 1 || fuseNumber > GeneratorPuzzle.FUSE_COUNT) {
                    throw new IllegalArgumentException(
                            "Saved inventory contains an unknown fuse.");
                }
                restoredItems.add(new InventoryItem(null, false, false, fuseNumber));
            } else if (savedItem.startsWith("key:") && savedItem.length() > 4) {
                restoredItems.add(new InventoryItem(savedItem.substring(4), false, false, 0));
            } else {
                throw new IllegalArgumentException("Saved inventory contains an unknown item.");
            }
        }
        if (savedFlashlightOn && !restoredFlashlight) {
            throw new IllegalArgumentException("Saved flashlight state is inconsistent.");
        }

        inventory.clear();
        inventory.addAll(restoredItems);
        selectedInventorySlot = selectedSlot;
        stamina = savedStamina;
        health = savedHealth;
        staminaExhausted = false;
        running = false;
        hasFlashlight = restoredFlashlight;
        flashlightOn = savedFlashlightOn;
        setX(savedX);
        setY(savedY);
        wasWalking = false;
        walkFrame = 0;
        walkAnimationTimer = 0;
        message = "";
        messageTimer = 0;
        foundDoorKey = null;
        actionAnimation = ActionAnimation.NONE;
        actionAnimationFrame = 0;
        setFacing(savedFacing);
    }

    // The front-facing picture, used for the HUD portrait (it should not turn around).
    public Image getPortrait() { return downImage; }

    public void draw(Graphics2D g) {
        if (!drawSpriteIfAvailable(g)) {
            // PLACEHOLDER: blue square with a white mark on the side the player is facing
            g.setColor(new Color(60, 140, 255));
            g.fillRect(getX(), getY(), getWidth(), getHeight());
            g.setColor(Color.WHITE);
            g.drawRect(getX(), getY(), getWidth(), getHeight());

            int cx = getX() + getWidth() / 2;
            int cy = getY() + getHeight() / 2;
            if (facing == UP) {
                g.fillRect(cx - 4, getY() + 2, 8, 4);
            } else if (facing == DOWN) {
                g.fillRect(cx - 4, getY() + getHeight() - 6, 8, 4);
            } else if (facing == LEFT) {
                g.fillRect(getX() + 2, cy - 4, 4, 8);
            } else {
                g.fillRect(getX() + getWidth() - 6, cy - 4, 4, 8);
            }
        }
        drawActionAnimation(g);
    }
}
