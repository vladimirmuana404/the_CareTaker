import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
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

    public static final class InventoryItem {
        private final String doorId;
        private final boolean flashlight;
        private final boolean baseballBat;

        private InventoryItem(String doorId, boolean flashlight, boolean baseballBat) {
            this.doorId = doorId;
            this.flashlight = flashlight;
            this.baseballBat = baseballBat;
        }

        public boolean isFlashlight() { return flashlight; }
        public boolean isBaseballBat() { return baseballBat; }
        public boolean isDoorKey() { return doorId != null; }
        public String getDoorId() { return doorId; }
        public String getDisplayName() {
            return flashlight ? "Flashlight"
                    : baseballBat ? "Baseball bat" : doorId.replace('_', ' ');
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

    private KeyHandler keys;
    private TileMap map;                                                  // current level's map
    private ArrayList<Furniture> furniture = new ArrayList<Furniture>();   // current level's furniture
    private ArrayList<InventoryItem> inventory = new ArrayList<InventoryItem>();
    private int selectedInventorySlot;
    private Image keyImage;
    private Image flashlightImage;
    private Image baseballBatImage;
    private boolean hasFlashlight;
    private boolean flashlightOn;
    private String gender = "male";

    private String message = "";
    private int messageTimer = 0;      // frames left before the message disappears
    private String foundDoorKey;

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
        int t = TileMap.TILE_SIZE;
        setX(col * t + (t - getWidth()) / 2);   // center on the tile
        setY(row * t + (t - getHeight()) / 2);
        setFacing(facingDirection);
        message = "";
        messageTimer = 0;
        foundDoorKey = null;
    }

    public void resetInventory() {
        inventory.clear();
        selectedInventorySlot = 0;
        hasFlashlight = false;
        flashlightOn = false;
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
            if (f.isSolid() && reach.intersects(f.getBounds())) {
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
            if (f.isKeyTouching(bounds)) {
                Rectangle keyBounds = f.getKeyBounds();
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
            foundDoorKey = key.takeKeyDoorId();
            showMessage("You picked up a key for " + foundDoorKey.replace('_', ' ') + ".");
            return;
        }

        Furniture nearest = findNearestFurniture();
        if (nearest != null) {
            if (nearest.hasAvailableFlashlight()) {
                if (!hasInventorySpace()) {
                    showMessage("Inventory full. Free a slot to pick up the flashlight.");
                    return;
                }
                if (!nearest.takeFlashlight()) {
                    throw new IllegalStateException("Available flashlight could not be collected.");
                }
                hasFlashlight = true;
                flashlightOn = true;
                inventory.add(new InventoryItem(null, true, false));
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
                int slot = inventory.size() + 1;
                inventory.add(new InventoryItem(null, false, true));
                showMessage("Bat added to slot " + slot + ". Select it and press E near the caretaker.");
                return;
            }
            if (nearest.hasKey()) {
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
        inventory.add(new InventoryItem(doorId, false, false));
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

    public boolean hasInventorySpace() { return inventory.size() < INVENTORY_CAPACITY; }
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
                restoredItems.add(new InventoryItem(null, true, false));
            } else if ("baseball_bat".equals(savedItem)) {
                restoredItems.add(new InventoryItem(null, false, true));
            } else if (savedItem.startsWith("key:") && savedItem.length() > 4) {
                restoredItems.add(new InventoryItem(savedItem.substring(4), false, false));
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
        setFacing(savedFacing);
    }

    // The front-facing picture, used for the HUD portrait (it should not turn around).
    public Image getPortrait() { return downImage; }

    public void draw(Graphics2D g) {
        if (drawSpriteIfAvailable(g)) {
            return;
        }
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
}
