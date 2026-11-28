import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Arc2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import javax.swing.JPanel;
import javax.swing.Timer;

// THE GAME LOOP lives here. About 60 times per second:
//   1. update()  -> move things, check collisions, check the doors
//   2. repaint() -> draw everything again
public class GamePanel extends JPanel implements ActionListener {

    private static final int BASE_VIEW_WIDTH = Room.SCREEN_COLS * TileMap.TILE_SIZE;
    private static final int BASE_VIEW_HEIGHT = Room.SCREEN_ROWS * TileMap.TILE_SIZE;

    private Timer timer;
    private KeyHandler keys = new KeyHandler();
    private Player player = new Player(keys);
    private static final int MENU = 0;
    private static final int PLAYING = 1;
    private int state = MENU;
    private MainMenu menu = new MainMenu();

    private House house = new House();
    private Room room; // the room the player is in right now
    private String currentKey; // key of that room, e.g. "bedroom1"
    private HashMap<String, Caretaker> caretakers = new HashMap<String, Caretaker>();
    private Caretaker caretaker;

    // DATA STRUCTURE: ArrayList of GameObject. It holds the furniture, doors,
    // Caretaker and player of the CURRENT room, so ONE loop can update and draw
    // all.
    private ArrayList<GameObject> gameObjects = new ArrayList<GameObject>();
    private ArrayList<String> roomKeyHints = new ArrayList<String>();
    private int keyHintIndex;
    private int keyHintTimer;

    private int bannerTimer = 0; // frames left for the room name banner
    private boolean darknessOn = true; // press L to turn it off while testing art
    private boolean gameFinished = false;
    private String escapedName = ""; // which exit the player used
    private BufferedImage darknessOverlay;
    private int viewportWidth = BASE_VIEW_WIDTH;
    private int viewportHeight = BASE_VIEW_HEIGHT;

    private void startGame() {
        house = new House();
        caretakers.clear();
        player.resetInventory();
        player.resetStamina();
        keys.inventorySlotPressed = -1;
        loadRoom(House.START_ROOM, null);
        gameFinished = false;
        darknessOn = menu.isDarknessOn();
        keys.interactPressed = false;
        state = PLAYING;
    }

    private void goToMenu() {
        keys.interactPressed = false;
        keys.inventorySlotPressed = -1;
        keys.backPressed = false;
        gameFinished = false;
        menu.reset();
        state = MENU;
    }

    public GamePanel() {
        setPreferredSize(new Dimension(BASE_VIEW_WIDTH, BASE_VIEW_HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(keys);

        loadRoom(House.START_ROOM, null);

        timer = new Timer(16, this); // calls actionPerformed every 16 ms
        timer.start();
    }

    // Shows a new room. 'fromKey' is the room the player just left (null at the
    // start).
    public void loadRoom(String key, String fromKey) {
        currentKey = key;
        room = house.getRoom(key);

        int col = room.getStartCol();
        int row = room.getStartRow();
        int facing = Player.DOWN;

        // ALGORITHM: LINEAR SEARCH through this room's doors to find the one that
        // leads back to the room we came from. The player appears right next to it.
        if (fromKey != null) {
            for (Door d : room.getDoors()) {
                if (!d.isExit() && d.getTargetRoom().equals(fromKey)) {
                    col = d.getInsideCol();
                    row = d.getInsideRow();
                    facing = d.getInsideFacing();
                }
            }
        }
        player.enterRoom(room, col, row, facing);
        roomKeyHints = room.getUnfoundKeyHints();
        keyHintIndex = 0;
        if (House.START_ROOM.equals(key) && !player.hasFlashlight()) {
            player.showMessage("A flashlight is nearby. Press E to pick it up.", 150);
            keyHintTimer = 150;
        } else {
            keyHintTimer = 0;
            showNextKeyHint();
        }

        gameObjects.clear();
        gameObjects.addAll(room.getFurniture()); // rugs come first, so they draw underneath
        gameObjects.addAll(room.getDoors());
        caretaker = null;
        if (room.hasCaretaker()) {
            caretaker = caretakers.get(key);
            if (caretaker == null) {
                caretaker = new Caretaker(room.getCaretakerCol(), room.getCaretakerRow());
                caretakers.put(key, caretaker);
            }
            gameObjects.add(caretaker);
        }
        gameObjects.add(player); // last = drawn on top

        bannerTimer = 60;
    }

    // GAME LOOP: called by the Timer.
    public void actionPerformed(ActionEvent e) {
        update();
        repaint();
    }

    private void update() {

        if (state == MENU) {
            String action = menu.update(keys);
            if (action.equals("play")) {
                startGame();
            } else if (action.equals("quit")) {
                System.exit(0);
            }
            return;
        }

        if (keys.backPressed) { // ESC while playing = back to the menu
            goToMenu();
            return;
        }
        keys.menuUp = false;
        keys.menuDown = false;
        keys.confirmPressed = false;

        if (keys.lightPressed) {
            keys.lightPressed = false;
            if (!player.toggleFlashlight()) {
                player.showMessage("Find the flashlight first.");
            }
        }

        if (gameFinished) {
            if (keys.interactPressed) { // E = back to the main menu
                goToMenu();
            }
            return;
        }

        if (keys.inventorySlotPressed >= 0) {
            player.selectInventorySlot(keys.inventorySlotPressed);
            keys.inventorySlotPressed = -1;
        }

        if (keys.interactPressed && useSelectedItemAtLockedDoor()) {
            keys.interactPressed = false;
        }
        if (keys.interactPressed && useSelectedItemOnCaretaker()) {
            keys.interactPressed = false;
        }

        for (GameObject obj : gameObjects) {
            obj.update(); // each object runs ITS OWN update() (polymorphism)
        }
        String unlockedDoorId = player.consumeFoundDoorKey();
        if (unlockedDoorId != null) {
            if (!player.addDoorKey(unlockedDoorId)) {
                throw new IllegalStateException("Picked-up key could not be stored in the inventory.");
            }
            roomKeyHints = room.getUnfoundKeyHints();
            keyHintIndex = 0;
            keyHintTimer = 150;
        }
        if (keyHintTimer > 0) {
            keyHintTimer--;
        } else {
            showNextKeyHint();
        }

        if (bannerTimer > 0) {
            bannerTimer--;
        }

        checkDoors();
    }

    private void showNextKeyHint() {
        if (keyHintIndex < roomKeyHints.size()) {
            player.showMessage(roomKeyHints.get(keyHintIndex++), 90);
            keyHintTimer = 90;
        }
    }

    private boolean useSelectedItemAtLockedDoor() {
        for (Door d : room.getDoors()) {
            if (!d.isLocked()) {
                continue;
            }
            Rectangle nearDoor = new Rectangle(d.getX() - 12, d.getY() - 12,
                    d.getWidth() + 24, d.getHeight() + 24);
            if (!player.getBounds().intersects(nearDoor)) {
                continue;
            }

            Player.InventoryItem selected = player.getSelectedInventoryItem();
            if (selected == null) {
                player.showMessage("Select a key from your inventory first.");
            } else if (selected.isDoorKey() && selected.getDoorId().equals(d.getDoorId())) {
                house.unlockDoor(d.getDoorId());
                player.consumeDoorKey(d.getDoorId());
                player.showMessage("You unlocked the door with the selected key.");
            } else if (selected.isDoorKey()) {
                player.showMessage("That key does not fit this door.");
            } else {
                player.showMessage("The selected item cannot unlock this door.");
            }
            return true;
        }
        return false;
    }

    private boolean isNearLockedDoor() {
        for (Door d : room.getDoors()) {
            if (!d.isLocked()) {
                continue;
            }
            Rectangle nearDoor = new Rectangle(d.getX() - 12, d.getY() - 12,
                    d.getWidth() + 24, d.getHeight() + 24);
            if (player.getBounds().intersects(nearDoor)) {
                return true;
            }
        }
        return false;
    }

    private boolean useSelectedItemOnCaretaker() {
        if (!isNearCaretaker()) {
            return false;
        }

        Player.InventoryItem selected = player.getSelectedInventoryItem();
        if (selected == null) {
            player.showMessage("Select the baseball bat to hit the caretaker.");
        } else if (selected.isBaseballBat()) {
            caretaker.stun();
            player.showMessage("The caretaker is stunned for "
                    + Caretaker.STUN_DURATION_SECONDS + " seconds.");
        } else {
            player.showMessage("Select the baseball bat to hit the caretaker.");
        }
        return true;
    }

    private boolean isNearCaretaker() {
        if (caretaker == null) {
            return false;
        }
        Rectangle reach = new Rectangle(player.getX() - 14, player.getY() - 14,
                player.getWidth() + 28, player.getHeight() + 28);
        return reach.intersects(caretaker.getBounds());
    }

    // Is the player walking through a door?
    private void checkDoors() {
        for (Door d : room.getDoors()) {
            if (player.getBounds().intersects(d.getBounds())) {
                if (d.isLocked()) {
                    if (player.getMessage().equals("")) {
                        player.showMessage("Select its key, then press E to unlock this door.");
                    }
                } else if (d.isExit()) {
                    gameFinished = true;
                    escapedName = d.getExitName();
                } else {
                    loadRoom(d.getTargetRoom(), currentKey); // go to the next room
                }
                return; // stop here: the room may have just changed
            }
        }
    }

    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int screenWidth = getWidth();
        int screenHeight = getHeight();
        if (screenWidth <= 0 || screenHeight <= 0) {
            return;
        }

        double scale = Math.min((double) screenWidth / BASE_VIEW_WIDTH,
                (double) screenHeight / BASE_VIEW_HEIGHT);
        viewportWidth = (int) Math.ceil(screenWidth / scale);
        viewportHeight = (int) Math.ceil(screenHeight / scale);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.scale(scale, scale);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 16-BIT LOOK: pictures are drawn small (16x16) and scaled up 3x.
        // NEAREST_NEIGHBOR keeps every pixel sharp instead of blurry.
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        if (state == MENU) {
            menu.draw(g2, viewportWidth, viewportHeight);
            g2.dispose();
            return;
        }

        int offsetX = (viewportWidth - room.getMap().getCols() * TileMap.TILE_SIZE) / 2;
        int offsetY = (viewportHeight - room.getMap().getRows() * TileMap.TILE_SIZE) / 2;
        g2.translate(offsetX, offsetY);
        room.getMap().draw(g2); // 1. floor and walls
        for (GameObject obj : gameObjects) {
            obj.draw(g2); // 2. rugs, furniture, doors, Caretaker, player
        }
        drawInteractPrompt(g2); // 3. "E" icon if the player is near furniture
        g2.translate(-offsetX, -offsetY);

        if (!player.hasFlashlight()) {
            drawBlackout(g2);
        } else if (darknessOn) {
            if (player.isFlashlightOn()) {
                drawDarkness(g2, offsetX, offsetY);
            } else {
                drawBlackout(g2);
            }
        }

        drawHud(g2); // 4. portrait, hearts, inventory slots
        drawMessage(g2); // 5. messages from the player
        drawBanner(g2); // 6. room name
        if (gameFinished) {
            drawFinished(g2);
        }
        g2.dispose();
    }

    // A small "E" key icon that floats above the player's head
    // whenever there is furniture close enough to interact with.
    private void drawInteractPrompt(Graphics2D g) {
        if (!player.getMessage().equals("")) {
            return; // hide it while a message is on screen
        }
        if (player.findNearestFurniture() == null && player.findNearestKey() == null
                && !isNearLockedDoor() && !isNearCaretaker()) {
            return; // nothing close enough
        }

        int size = 22;
        int bob = (int) (Math.sin(System.currentTimeMillis() / 180.0) * 3); // floats up and down
        int headTop = player.getY() + player.getHeight() - GameObject.CHARACTER_SIZE * 15 / 16;
        int x = player.getX() + player.getWidth() / 2 - size / 2;
        int y = headTop - size - 2 + bob;

        g.setColor(new Color(10, 10, 30, 235));
        g.fillRect(x, y, size, size);
        g.setColor(new Color(250, 226, 132)); // gold border
        g.drawRect(x, y, size, size);
        g.setFont(new Font("Monospaced", Font.BOLD, 16));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString("E", x + (size - fm.stringWidth("E")) / 2, y + 16);
    }

    // Lights out: the whole screen goes almost completely black.
    private void drawBlackout(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 220));
        g.fillRect(0, 0, viewportWidth, viewportHeight);
    }

    // Dark overlay with a soft beam of light in the direction the player faces.
    private void drawDarkness(Graphics2D g, int offsetX, int offsetY) {
        int width = viewportWidth;
        int height = viewportHeight;
        if (width <= 0 || height <= 0) {
            return;
        }
        if (darknessOverlay == null || darknessOverlay.getWidth() != width
                || darknessOverlay.getHeight() != height) {
            darknessOverlay = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        }

        Point2D center = new Point2D.Float(offsetX + player.getX() + player.getWidth() / 2,
                offsetY + player.getY() + player.getHeight() / 2);
        float radius = 160f;
        float beamAngle = player.getFacing() == Player.UP ? 90f
                : player.getFacing() == Player.DOWN ? 270f
                : player.getFacing() == Player.LEFT ? 180f : 0f;
        Shape beam = new Arc2D.Float((float) center.getX() - radius,
                (float) center.getY() - radius, radius * 2, radius * 2,
                beamAngle - 35f, 70f, Arc2D.PIE);

        Graphics2D overlay = darknessOverlay.createGraphics();
        overlay.setComposite(AlphaComposite.Src);
        overlay.setColor(new Color(0, 0, 0, 220));
        overlay.fillRect(0, 0, width, height);
        overlay.setComposite(AlphaComposite.DstOut);

        Point2D characterCenter = new Point2D.Float(
                offsetX + player.getX() + player.getWidth() / 2,
                offsetY + player.getY() + player.getHeight()
                        - GameObject.CHARACTER_SIZE * 15 / 16 + GameObject.CHARACTER_SIZE / 2);
        float[] characterFractions = { 0f, 0.65f, 1f };
        Color[] characterColors = {
                new Color(0, 0, 0, 230), new Color(0, 0, 0, 180), new Color(0, 0, 0, 0)
        };
        overlay.setPaint(new RadialGradientPaint(characterCenter, 42f,
                characterFractions, characterColors));
        overlay.fillRect(0, 0, width, height);

        overlay.setClip(beam);
        float[] fractions = { 0f, 0.7f, 1f };
        Color[] colors = { new Color(0, 0, 0, 255), new Color(0, 0, 0, 150), new Color(0, 0, 0, 0) };
        overlay.setPaint(new RadialGradientPaint(center, radius, fractions, colors));
        overlay.fillRect(0, 0, width, height);
        overlay.dispose();

        g.drawImage(darknessOverlay, 0, 0, null);
    }

    // Top-left panel like the legend in your concept art.
    private void drawHud(Graphics2D g) {
        g.setColor(new Color(16, 18, 40, 225));
        g.fillRect(10, 10, 212, 190);
        g.setColor(new Color(90, 90, 160));
        g.drawRect(10, 10, 212, 190);

        // portrait
        g.setColor(new Color(40, 30, 40));
        g.fillRect(18, 18, 44, 44);
        g.setColor(new Color(150, 110, 90));
        g.drawRect(18, 18, 44, 44);
        if (player.getPortrait() != null) {
            g.drawImage(player.getPortrait(), 24, 24, 32, 32, null);
        } else {
            g.setColor(new Color(60, 140, 255));
            g.fillRect(24, 24, 32, 32);
        }

        // hearts
        for (int i = 0; i < 3; i++) {
            drawHeart(g, 72 + i * 28, 30, i < player.getHealth());
        }

        g.setColor(new Color(255, 255, 255, 190));
        g.setFont(new Font("Monospaced", Font.PLAIN, 10));
        g.drawString("STAMINA", 18, 68);
        double staminaRatio = player.getStamina() / Player.MAX_STAMINA;
        g.setColor(new Color(30, 32, 66));
        g.fillRect(64, 58, 146, 10);
        if (staminaRatio > 0) {
            g.setColor(staminaRatio <= 0.25 ? new Color(220, 72, 76)
                    : staminaRatio <= 0.5 ? new Color(238, 190, 70)
                    : new Color(80, 196, 128));
            g.fillRect(65, 59, (int) (144 * staminaRatio), 8);
        }
        g.setColor(new Color(100, 100, 170));
        g.drawRect(64, 58, 146, 10);

        g.setColor(new Color(255, 255, 255, 190));
        g.drawString("ITEMS (1-4)", 18, 82);
        ArrayList<Player.InventoryItem> inventory = player.getInventoryItems();
        for (int i = 0; i < Player.INVENTORY_CAPACITY; i++) {
            int slotX = 18 + i * 42;
            int slotY = 88;
            Player.InventoryItem item = i < inventory.size() ? inventory.get(i) : null;
            g.setColor(new Color(30, 32, 66));
            g.fillRect(slotX, slotY, 30, 30);
            boolean selected = i == player.getSelectedInventorySlot();
            g.setColor(selected ? new Color(250, 210, 90) : new Color(100, 100, 170));
            g.drawRect(slotX, slotY, 30, 30);
            if (item != null && item.isFlashlight() && player.getFlashlightImage() != null) {
                g.drawImage(player.getFlashlightImage(), slotX + 7, slotY + 7, 16, 16, null);
            } else if (item != null && item.isBaseballBat() && player.getBaseballBatImage() != null) {
                g.drawImage(player.getBaseballBatImage(), slotX + 5, slotY + 5, 20, 20, null);
            } else if (item != null && item.isDoorKey() && player.getKeyImage() != null) {
                g.drawImage(player.getKeyImage(), slotX + 7, slotY + 4, 16, 21, null);
            }
            g.setColor(new Color(255, 255, 255, 190));
            g.drawString(Integer.toString(i + 1), slotX + 11, 130);
        }

        Player.InventoryItem selectedItem = player.getSelectedInventoryItem();
        String selectionLabel = selectedItem == null ? "Selected: Empty"
                : "Selected: " + selectedItem.getDisplayName();
        g.setColor(new Color(255, 255, 255, 190));
        g.drawString(selectionLabel, 18, 148);

        g.setColor(new Color(255, 255, 255, 170));
        g.setFont(new Font("Monospaced", Font.PLAIN, 12));
        String controls = "WASD move   SHIFT run   1-4 select   E use   F light";
        int controlsWidth = g.getFontMetrics().stringWidth(controls);
        g.drawString(controls, viewportWidth - controlsWidth - 10, 24);
    }

    // DATA STRUCTURE: 2D array. A heart drawn as big pixels (0 = empty, 1 = red, 2
    // = shine).
    private static final int[][] HEART = {
            { 0, 1, 1, 0, 1, 1, 0 },
            { 1, 2, 1, 1, 1, 1, 1 },
            { 1, 1, 1, 1, 1, 1, 1 },
            { 0, 1, 1, 1, 1, 1, 0 },
            { 0, 0, 1, 1, 1, 0, 0 },
            { 0, 0, 0, 1, 0, 0, 0 }
    };

    private void drawHeart(Graphics2D g, int x, int y, boolean filled) {
        for (int row = 0; row < HEART.length; row++) {
            for (int col = 0; col < HEART[row].length; col++) {
                int cell = HEART[row][col];
                if (cell == 0) {
                    continue; // skip empty pixels
                }
                if (!filled) {
                    g.setColor(new Color(70, 40, 52));
                } else if (cell == 2) {
                    g.setColor(new Color(255, 170, 180));
                } else {
                    g.setColor(new Color(224, 56, 70));
                }
                g.fillRect(x + col * 3, y + row * 3, 3, 3); // each pixel is 3x3 on screen
            }
        }
    }

    private void drawMessage(Graphics2D g) {
        String message = player.getMessage();
        if (message.equals("")) {
            return;
        }
        g.setColor(new Color(10, 10, 30, 215));
        g.fillRect(120, viewportHeight - 56, viewportWidth - 240, 40);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Monospaced", Font.BOLD, 16));
        drawCentered(g, message, viewportHeight - 30);
    }

    private void drawBanner(Graphics2D g) {
        if (bannerTimer <= 0) {
            return;
        }
        g.setColor(new Color(16, 18, 40, 230));
        g.fillRect(viewportWidth / 2 - 210, 150, 420, 50);
        g.setColor(new Color(90, 90, 160));
        g.drawRect(viewportWidth / 2 - 210, 150, 420, 50);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Monospaced", Font.BOLD, 22));
        drawCentered(g, room.getName(), 183);
    }

    private void drawFinished(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 215));
        g.fillRect(0, 0, viewportWidth, viewportHeight);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Monospaced", Font.BOLD, 30));
        drawCentered(g, "You escaped through the " + escapedName + "!", viewportHeight / 2 - 10);
        g.setFont(new Font("Monospaced", Font.PLAIN, 16));
        drawCentered(g, "You found your way out.", viewportHeight / 2 + 24);
        drawCentered(g, "Press E to play again.", viewportHeight / 2 + 54);
    }

    // Helper: writes text in the horizontal middle of the panel.
    private void drawCentered(Graphics2D g, String text, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (viewportWidth - fm.stringWidth(text)) / 2, y);
    }
}
