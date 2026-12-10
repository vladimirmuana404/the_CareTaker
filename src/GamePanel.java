import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Properties;
import java.io.IOException;
import javax.swing.JPanel;
import javax.swing.JOptionPane;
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
    private static final int PAUSED = 2;
    private int state = MENU;
    private MainMenu menu = new MainMenu();
    private final BackgroundMusic menuMusic = new BackgroundMusic("assets/sounds/bgm1.mp3", "menu-bgm");
    private final BackgroundMusic gameplayMusic = new BackgroundMusic("assets/sounds/bgm2.mp3", "gameplay-bgm");
    private final BackgroundMusic chaseMusic = new BackgroundMusic("assets/sounds/bgm3.mp3", "chase-bgm");
    private final SoundEffect doorOpeningSound = new SoundEffect("assets/sounds/door_opening.mp3");
    private final SoundEffect sprintingSound = new SoundEffect("assets/sounds/player_sprinting.mp3");
    private final SoundEffect searchingDrawerSound = new SoundEffect("assets/sounds/searching_drawer.mp3");
    private final SoundEffect caretakerNoticedSound =
            new SoundEffect("assets/sounds/caretaker_noticed_player.mp3");
    private final SoundEffect caretakerConfusedSound =
            new SoundEffect("assets/sounds/caretaker_confused.mp3");
    private final SoundEffect caretakerFindingSound =
            new SoundEffect("assets/sounds/caretaker_finding.mp3");
    private final SoundEffect escapeSound =
            new SoundEffect("assets/sounds/player_escapes.mp3");
    private final HeartbeatSFX heartbeatSFX =
            new HeartbeatSFX("assets/sounds/player_heartbeat.mp3");
    private final HoverSound menuHoverSound = new HoverSound();
    private final HoverSound menuClickSound = new HoverSound("assets/sounds/cursor_click_bgm.wav");
    private final NoiseSystem noiseSystem = new NoiseSystem();
    private boolean chaseMusicActive;
    private boolean sprintingSoundActive;

    private House house = new House();
    private Room room; // the room the player is in right now
    private String currentKey; // key of that room, e.g. "bedroom1"
    private static final boolean CARETAKER_ENABLED = true;
    private HashSet<String> visitedRooms = new HashSet<String>();
    private Caretaker caretaker;
    private String caretakerRoomKey;
    private boolean playerHidden;
    private boolean puzzleDialogOpen;
    private final GeneratorPuzzle generatorPuzzle = new GeneratorPuzzle();
    private boolean frontExitKeypadOpen;
    private String frontExitPin = "";
    private String frontExitKeypadStatus = "Enter 4-digit PIN";
    private long frontExitWrongPinUntilNanos;
    private final Image frontExitKeypadImage =
            AssetLoader.load("images/doors/digital_lock_black_screen.png");
    private Furniture activePuzzleNote;
    private Furniture hidingSpot;
    private int hideReturnX;
    private int hideReturnY;
    private int hideReturnFacing;
    private long hideSearchUntilNanos;
    private static final long HIDE_SEARCH_DURATION_NANOS = 5_000_000_000L;
    private static final long CARETAKER_ROOM_ROAM_DURATION_NANOS = 5_000_000_000L;
    private static final long OPENING_FADE_DURATION_NANOS = 1_800_000_000L;
    private static final long OPENING_DIZZY_DURATION_NANOS = 2_500_000_000L;
    private static final long OPENING_DIALOGUE_DELAY_NANOS = 1_500_000_000L;
    private static final long OPENING_DIALOGUE_SLIDE_NANOS = 500_000_000L;
    private static final long OPENING_TEXT_CHARACTER_NANOS = 32_000_000L;
    private static final long OPENING_LYING_POSE_NANOS = 2_400_000_000L;
    // Edit these strings to change the new-game wake-up dialogue.
    private static final String[] OPENING_DIALOGUE = {
            "Ugh...",
            "My head hurts so bad... What happened?",
            "This isn't the hallway. Where am I?",
            "Wait... the front door. That caretaker locked me in!",
            "I need to keep quiet, find a way out, and make sure she doesn't see me."
    };
    private String caretakerRoamDestination;
    private long caretakerRoamUntilNanos;
    private final ArrayList<String> caretakerRoamDestinations = new ArrayList<String>();
    private int caretakerRoamDestinationIndex;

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
    private boolean gameLost = false;
    private boolean playerCaught;
    private long respawnAtNanos;
    private String escapedName = ""; // which exit the player used
    private long lastAutoSaveNanos;
    private long nextRunningFootstepAtNanos;
    private long wakeFadeStartedAtNanos;
    private boolean openingSequenceActive;
    private long openingSequenceStartedAtNanos;
    private long openingDialoguePanelStartedAtNanos;
    private long openingDialogueLineStartedAtNanos;
    private int openingDialogueLineIndex;
    private boolean openingDialogueLineRevealed;
    private static final long WAKE_FADE_DURATION_NANOS = 3_000_000_000L;
    private BufferedImage darknessOverlay;
    private int viewportWidth = BASE_VIEW_WIDTH;
    private int viewportHeight = BASE_VIEW_HEIGHT;
    private int menuPaintFrame;

    private void startGame(String gender) {
        noiseSystem.clearEvents();
        generatorPuzzle.restoreState(0, 0, false);
        nextRunningFootstepAtNanos = 0;
        house = new House();
        visitedRooms.clear();
        visitedRooms.add("living");
        Room caretakerHome = house.getRoom(House.CARETAKER_HOME_ROOM);
        house.unlockDoor(House.CARETAKER_HOME_DOOR_ID);
        caretaker = CARETAKER_ENABLED
                ? new Caretaker(caretakerHome.getCaretakerCol(), caretakerHome.getCaretakerRow())
                : null;
        caretakerRoomKey = caretakerHome.getKey();
        playerHidden = false;
        hideSearchUntilNanos = 0;
        resetCaretakerRoaming();
        playerCaught = false;
        setSprintingSoundActive(false);
        hidingSpot = null;
        player.setGender(gender);
        player.resetInventory();
        player.resetStamina();
        player.resetHealth();
        clearGameplayInputs();
        keys.backPressed = false;
        keys.confirmPressed = false;
        loadRoom(House.START_ROOM, null);
        gameFinished = false;
        gameLost = false;
        escapedName = "";
        darknessOn = menu.isDarknessOn();
        keys.interactPressed = false;
        wakeFadeStartedAtNanos = 0;
        openingSequenceActive = true;
        openingSequenceStartedAtNanos = System.nanoTime();
        openingDialoguePanelStartedAtNanos = openingSequenceStartedAtNanos + OPENING_DIALOGUE_DELAY_NANOS;
        openingDialogueLineStartedAtNanos = openingDialoguePanelStartedAtNanos + OPENING_DIALOGUE_SLIDE_NANOS;
        openingDialogueLineIndex = 0;
        openingDialogueLineRevealed = false;
        menuHoverSound.stop();
        menuMusic.stop();
        state = PLAYING;
        gameplayMusic.start();
        lastAutoSaveNanos = System.nanoTime();
        saveGame();
    }

    private void goToMenu() {
        if (playerCaught && player.getHealth() == 0) {
            gameFinished = true;
            gameLost = true;
        }
        playerCaught = false;
        saveGame();
        keys.interactPressed = false;
        keys.hidePressed = false;
        keys.dropPressed = false;
        keys.inventorySlotPressed = -1;
        keys.backPressed = false;
        gameFinished = false;
        gameLost = false;
        menu.reset();
        chaseMusic.stop();
        doorOpeningSound.stop();
        sprintingSound.stop();
        searchingDrawerSound.stop();
        heartbeatSFX.stop();
        chaseMusicActive = false;
        gameplayMusic.stop();
        state = MENU;
        menuMusic.start();
        updateMenuCursor();
    }

    private void pauseGame() {
        setSprintingSoundActive(false);
        saveGame();
        state = PAUSED;
        menu.showPauseMenu();
        menuMusic.stop();
        gameplayMusic.stop();
        chaseMusic.stop();
        chaseMusicActive = false;
        heartbeatSFX.stop();
        clearGameplayInputs();
        keys.menuUp = false;
        keys.menuDown = false;
        keys.confirmPressed = false;
        keys.backPressed = false;
        updateMenuCursor();
    }

    private void clearGameplayInputs() {
        keys.up = false;
        keys.down = false;
        keys.left = false;
        keys.right = false;
        keys.run = false;
        keys.interactPressed = false;
        keys.lightPressed = false;
        keys.hidePressed = false;
        keys.dropPressed = false;
        keys.advancePressed = false;
        keys.inventorySlotPressed = -1;
    }

    private void resumeGame() {
        state = PLAYING;
        keys.backPressed = false;
        updateChaseMusic();
        saveGame();
        updateMenuCursor();
    }

    public void saveGame() {
        if (state != PLAYING && state != PAUSED) {
            return;
        }

        try {
            Properties data = new Properties();
            data.setProperty("version", "3");
            data.setProperty("gender", player.getGender());
            data.setProperty("room", currentKey);
            data.setProperty("player.x", Integer.toString(player.getX()));
            data.setProperty("player.y", Integer.toString(player.getY()));
            data.setProperty("player.facing", Integer.toString(player.getFacing()));
            data.setProperty("player.stamina", Double.toString(player.getStamina()));
            data.setProperty("player.health", Integer.toString(player.getHealth()));
            data.setProperty("player.selectedSlot", Integer.toString(player.getSelectedInventorySlot()));
            data.setProperty("player.flashlightOn", Boolean.toString(player.isFlashlightOn()));
            ArrayList<String> inventory = player.getInventorySaveData();
            data.setProperty("player.inventory.count", Integer.toString(inventory.size()));
            for (int i = 0; i < inventory.size(); i++) {
                data.setProperty("player.inventory." + i, inventory.get(i));
            }
            data.setProperty("darknessOn", Boolean.toString(darknessOn));
            data.setProperty("gameFinished", Boolean.toString(gameFinished));
            data.setProperty("gameLost", Boolean.toString(gameLost));
            data.setProperty("player.hidden", Boolean.toString(playerHidden));
            if (playerHidden && hidingSpot != null) {
                int hidingSpotIndex = room.getFurniture().indexOf(hidingSpot);
                if (hidingSpotIndex < 0) {
                    throw new IllegalStateException("The active hiding spot is not in this room.");
                }
                data.setProperty("player.hiddenSpotIndex", Integer.toString(hidingSpotIndex));
                data.setProperty("player.hideReturnX", Integer.toString(hideReturnX));
                data.setProperty("player.hideReturnY", Integer.toString(hideReturnY));
                data.setProperty("player.hideReturnFacing", Integer.toString(hideReturnFacing));
            }
            data.setProperty("escapedName", escapedName);
            data.setProperty("rooms.visited.count", Integer.toString(visitedRooms.size()));
            int visitedIndex = 0;
            for (String visitedRoom : visitedRooms) {
                data.setProperty("rooms.visited." + visitedIndex++, visitedRoom);
            }
            if (caretaker != null) {
                data.setProperty("caretaker.room", caretakerRoomKey);
                data.setProperty("caretaker.x", Integer.toString(caretaker.getX()));
                data.setProperty("caretaker.y", Integer.toString(caretaker.getY()));
            }

            HashSet<String> unlockedDoors = new HashSet<String>();
            String[] roomKeys = House.getRoomKeys();
            for (String roomKey : roomKeys) {
                Room savedRoom = house.getRoom(roomKey);
                String prefix = "room." + roomKey + ".";
                ArrayList<Furniture> furniture = savedRoom.getFurniture();
                int staticFurnitureCount = furniture.size() - savedRoom.getDroppedItems().size();
                data.setProperty(prefix + "furniture.count", Integer.toString(staticFurnitureCount));
                for (int i = 0; i < staticFurnitureCount; i++) {
                    Furniture item = furniture.get(i);
                    String itemPrefix = prefix + "furniture." + i + ".";
                    data.setProperty(itemPrefix + "key",
                            item.getKeyDoorId() == null ? "" : item.getKeyDoorId());
                    data.setProperty(itemPrefix + "keyRevealed",
                            Boolean.toString(item.hasRevealedKey()));
                    data.setProperty(itemPrefix + "flashlightCollected",
                            Boolean.toString(item.isFlashlightCollected()));
                    data.setProperty(itemPrefix + "baseballBatCollected",
                            Boolean.toString(item.isBaseballBatCollected()));
                    data.setProperty(itemPrefix + "puzzleDiscovered",
                            Boolean.toString(item.isPuzzleDiscovered()));
                    data.setProperty(itemPrefix + "fuseCollected",
                            Boolean.toString(item.isFuseCollected()));
                    data.setProperty(itemPrefix + "hiddenFuseRevealed",
                            Boolean.toString(item.isHiddenFuseRevealed()));
                }
                ArrayList<Furniture> droppedItems = savedRoom.getDroppedItems();
                data.setProperty(prefix + "dropped.count",
                        Integer.toString(droppedItems.size()));
                for (int i = 0; i < droppedItems.size(); i++) {
                    Furniture item = droppedItems.get(i);
                    String itemPrefix = prefix + "dropped." + i + ".";
                    data.setProperty(itemPrefix + "type", item.getDroppedItemType());
                    data.setProperty(itemPrefix + "doorId",
                            item.getDroppedDoorId() == null ? "" : item.getDroppedDoorId());
                    data.setProperty(itemPrefix + "fuseNumber",
                            Integer.toString(item.getDroppedFuseNumber()));
                    data.setProperty(itemPrefix + "x", Integer.toString(item.getX()));
                    data.setProperty(itemPrefix + "y", Integer.toString(item.getY()));
                }
                for (Door door : savedRoom.getDoors()) {
                    if (!door.isLocked()) {
                        unlockedDoors.add(door.getDoorId());
                    }
                }
            }
            data.setProperty("doors.unlocked.count", Integer.toString(unlockedDoors.size()));
            int doorIndex = 0;
            for (String doorId : unlockedDoors) {
                data.setProperty("doors.unlocked." + doorIndex++, doorId);
            }
            data.setProperty("generator.foundFuses", Integer.toString(
                    generatorPuzzle.getFoundFusesMask()));
            data.setProperty("generator.installedFuses", Integer.toString(
                    generatorPuzzle.getInstalledFusesMask()));
            data.setProperty("generator.powered", Boolean.toString(
                    generatorPuzzle.isPowered()));

            SaveGame.save(data);
        } catch (IOException e) {
            System.err.println("Unable to save game: " + e.getMessage());
            if (state == PLAYING) {
                player.showMessage("Save failed: " + e.getMessage());
            } else {
                menu.showNotice("Save failed: " + e.getMessage());
            }
        }
    }

    private void loadGame() {
        try {
            Properties data = SaveGame.load();
            if (data == null) {
                menu.showNotice("No saved game was found.");
                return;
            }
            restoreGame(data);
            menu.showNotice("");
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Unable to load game: " + e.getMessage());
            menu.showNotice("Load failed: " + e.getMessage());
        }
    }

    private void restoreGame(Properties data) {
        noiseSystem.clearEvents();
        String saveVersion = requiredProperty(data, "version");
        boolean legacySave = "1".equals(saveVersion);
        boolean previousLayoutSave = "2".equals(saveVersion);
        if (!legacySave && !previousLayoutSave && !"3".equals(saveVersion)) {
            throw new IllegalArgumentException("Unsupported save version.");
        }
        String gender = requiredProperty(data, "gender");
        if (!"male".equals(gender) && !"female".equals(gender)) {
            throw new IllegalArgumentException("Saved character gender is invalid.");
        }
        String roomKey = requiredProperty(data, "room");
        if (!House.isKnownRoom(roomKey)) {
            throw new IllegalArgumentException("Saved room is unknown.");
        }

        house = new House();
        visitedRooms.clear();
        HashSet<String> knownDoorIds = new HashSet<String>();
        String[] roomKeys = House.getRoomKeys();
        HashSet<String> knownRooms = new HashSet<String>();
        for (String key : roomKeys) {
            knownRooms.add(key);
        }
        for (String key : roomKeys) {
            Room savedRoom = house.getRoom(key);
            for (Door door : savedRoom.getDoors()) {
                knownDoorIds.add(door.getDoorId());
            }
        }

        int unlockedCount = parseInt(data, "doors.unlocked.count", 0, knownDoorIds.size());
        for (int i = 0; i < unlockedCount; i++) {
            String doorId = requiredProperty(data, "doors.unlocked." + i);
            if (!knownDoorIds.contains(doorId)) {
                throw new IllegalArgumentException("Saved door is unknown.");
            }
            house.unlockDoor(doorId);
        }

        for (String key : roomKeys) {
            Room savedRoom = house.getRoom(key);
            String prefix = "room." + key + ".";
            if (data.containsKey(prefix + "dropped.count")) {
                int droppedCount = parseInt(data, prefix + "dropped.count", 0, 256);
                for (int i = 0; i < droppedCount; i++) {
                    String itemPrefix = prefix + "dropped." + i + ".";
                    String type = requiredProperty(data, itemPrefix + "type");
                    String doorId = requiredProperty(data, itemPrefix + "doorId");
                    int fuseNumber = "fuse".equals(type)
                            ? parseInt(data, itemPrefix + "fuseNumber", 1,
                                    GeneratorPuzzle.FUSE_COUNT)
                            : 0;
                    int itemX = parseInt(data, itemPrefix + "x", 0,
                            savedRoom.getMap().getCols() * TileMap.TILE_SIZE - 24);
                    int itemY = parseInt(data, itemPrefix + "y", 0,
                            savedRoom.getMap().getRows() * TileMap.TILE_SIZE - 24);
                    if ("key".equals(type) ? !knownDoorIds.contains(doorId)
                            : "fuse".equals(type) ? fuseNumber == 0
                            : !doorId.isEmpty()) {
                        throw new IllegalArgumentException("Saved dropped item is invalid.");
                    }
                    savedRoom.addDroppedItem(itemX, itemY, type,
                            "key".equals(type) ? doorId : null, fuseNumber);
                }
            }
            ArrayList<Furniture> furniture = savedRoom.getFurniture();
            int staticFurnitureCount = furniture.size() - savedRoom.getDroppedItems().size();
            int savedCount = parseInt(data, prefix + "furniture.count", 0, staticFurnitureCount);
            int hiddenFuseCount = countHiddenFuseContainers(furniture);
            int legacyFurnitureCount = staticFurnitureCount
                    - countPuzzleNotes(furniture) - hiddenFuseCount;
            int previousLayoutFurnitureCount = staticFurnitureCount
                    + hiddenFuseCount;
            if (savedCount != staticFurnitureCount
                    && !((legacySave || previousLayoutSave)
                            && savedCount == (previousLayoutSave
                                    ? previousLayoutFurnitureCount
                                    : legacyFurnitureCount))) {
                throw new IllegalArgumentException("Saved room contents do not match this game version.");
            }
            for (int i = 0; i < staticFurnitureCount; i++) {
                if (i >= savedCount) {
                    break;
                }
                String itemPrefix = prefix + "furniture." + i + ".";
                String savedDoorKey = requiredProperty(data, itemPrefix + "key");
                boolean savedKeyRevealed = parseBoolean(data, itemPrefix + "keyRevealed");
                Furniture item = furniture.get(i);
                if (legacySave && House.PUZZLE_EXIT_DOOR_ID.equals(savedDoorKey)
                        && !item.hasKey()) {
                    savedDoorKey = "";
                    savedKeyRevealed = false;
                }
                boolean puzzleDiscovered = legacySave
                        ? data.containsKey(itemPrefix + "puzzleDiscovered")
                                && parseBoolean(data, itemPrefix + "puzzleDiscovered")
                        : parseBoolean(data, itemPrefix + "puzzleDiscovered");
                item.restoreSavedState(
                        savedDoorKey.isEmpty() ? null : savedDoorKey,
                        savedKeyRevealed,
                        parseBoolean(data, itemPrefix + "flashlightCollected"),
                        parseBoolean(data, itemPrefix + "baseballBatCollected"),
                        puzzleDiscovered,
                        data.containsKey(itemPrefix + "fuseCollected")
                                && parseBoolean(data, itemPrefix + "fuseCollected"),
                        data.containsKey(itemPrefix + "hiddenFuseRevealed")
                                && parseBoolean(data, itemPrefix + "hiddenFuseRevealed"));
            }
        }

        Room roomToLoad = house.getRoom(roomKey);
        int x = parseInt(data, "player.x", 0, BASE_VIEW_WIDTH - player.getWidth());
        int y = parseInt(data, "player.y", 0, BASE_VIEW_HEIGHT - player.getHeight());
        int facing = parseInt(data, "player.facing", Player.UP, Player.RIGHT);
        int selectedSlot = parseInt(data, "player.selectedSlot", 0, Player.INVENTORY_CAPACITY - 1);
        int inventoryCount = parseInt(data, "player.inventory.count", 0, Player.INVENTORY_CAPACITY);
        ArrayList<String> inventory = new ArrayList<String>();
        for (int i = 0; i < inventoryCount; i++) {
            String savedItem = requiredProperty(data, "player.inventory." + i);
            if (legacySave && ("key:" + House.PUZZLE_EXIT_DOOR_ID).equals(savedItem)) {
                continue;
            }
            if (savedItem.startsWith("key:") && !knownDoorIds.contains(savedItem.substring(4))) {
                throw new IllegalArgumentException("Saved inventory contains an unknown key.");
            }
            inventory.add(savedItem);
        }
        double stamina = parseDouble(data, "player.stamina", 0, Player.MAX_STAMINA);
        int health = data.containsKey("player.health")
                ? parseInt(data, "player.health", 0, 3)
                : 3;
        boolean flashlightOn = parseBoolean(data, "player.flashlightOn");
        boolean restoredDarkness = parseBoolean(data, "darknessOn");
        boolean restoredFinished = parseBoolean(data, "gameFinished");
        boolean restoredLost = data.containsKey("gameLost")
                ? parseBoolean(data, "gameLost")
                : false;
        String restoredEscapeName = requiredProperty(data, "escapedName");
        boolean restoredHidden = data.containsKey("player.hidden")
                && parseBoolean(data, "player.hidden");
        String restoredCaretakerRoom = data.containsKey("caretaker.room")
                ? requiredProperty(data, "caretaker.room")
                : "living";
        if (!knownRooms.contains(restoredCaretakerRoom)) {
            throw new IllegalArgumentException("Saved caretaker room is unknown.");
        }
        int restoredCaretakerX = data.containsKey("caretaker.x")
                ? parseInt(data, "caretaker.x", 0, BASE_VIEW_WIDTH)
                : 0;
        int restoredCaretakerY = data.containsKey("caretaker.y")
                ? parseInt(data, "caretaker.y", 0, BASE_VIEW_HEIGHT)
                : 0;
        int foundFuses = data.containsKey("generator.foundFuses")
                ? parseInt(data, "generator.foundFuses", 0,
                        GeneratorPuzzle.ALL_FUSES_MASK)
                : 0;
        int installedFuses = data.containsKey("generator.installedFuses")
                ? parseInt(data, "generator.installedFuses", 0,
                        GeneratorPuzzle.ALL_FUSES_MASK)
                : 0;
        boolean generatorPowered = data.containsKey("generator.powered")
                && parseBoolean(data, "generator.powered");
        generatorPuzzle.restoreState(foundFuses, installedFuses, generatorPowered);
        for (String restoreRoomKey : roomKeys) {
            for (Furniture item : house.getRoom(restoreRoomKey).getFurniture()) {
                if (item.getFuseNumber() != 0) {
                    int fuseMask = 1 << (item.getFuseNumber() - 1);
                    boolean found = (foundFuses & fuseMask) != 0;
                    item.restoreFuseState(found, found);
                }
            }
        }
        if (generatorPowered) {
            house.unlockDoor(House.KITCHEN_GARAGE_EXIT_DOOR_ID);
        }

        if (x + player.getWidth() > roomToLoad.getMap().getCols() * TileMap.TILE_SIZE
                || y + player.getHeight() > roomToLoad.getMap().getRows() * TileMap.TILE_SIZE) {
            throw new IllegalArgumentException("Saved player position is outside the room.");
        }
        if (restoredFinished && !restoredLost && restoredEscapeName.isEmpty()) {
            throw new IllegalArgumentException("Saved ending state is incomplete.");
        }

        if (data.containsKey("rooms.visited.count")) {
            int visitedCount = parseInt(data, "rooms.visited.count", 0, roomKeys.length);
            for (int i = 0; i < visitedCount; i++) {
                String visitedRoom = requiredProperty(data, "rooms.visited." + i);
                if (!knownRooms.contains(visitedRoom)) {
                    throw new IllegalArgumentException("Saved visited room is unknown.");
                }
                visitedRooms.add(visitedRoom);
            }
        }
        visitedRooms.add("living");
        visitedRooms.add(roomKey);
        Room caretakerRoom = house.getRoom(restoredCaretakerRoom);
        if (CARETAKER_ENABLED) {
            caretaker = new Caretaker(caretakerRoom.getCaretakerCol(), caretakerRoom.getCaretakerRow());
            caretakerRoomKey = restoredCaretakerRoom;
            if (data.containsKey("caretaker.x") && data.containsKey("caretaker.y")) {
                if (restoredCaretakerX + caretaker.getWidth() > caretakerRoom.getMap().getCols() * TileMap.TILE_SIZE
                        || restoredCaretakerY + caretaker.getHeight() > caretakerRoom.getMap().getRows()
                                * TileMap.TILE_SIZE) {
                    throw new IllegalArgumentException("Saved caretaker position is outside the room.");
                }
                caretaker.setX(restoredCaretakerX);
                caretaker.setY(restoredCaretakerY);
            }
        } else {
            caretaker = null;
            caretakerRoomKey = null;
        }
        player.setGender(gender);
        loadRoom(roomKey, null);
        player.restoreSavedState(inventory, selectedSlot, stamina, health,
                facing, x, y, flashlightOn);
        playerHidden = restoredHidden;
        hideSearchUntilNanos = 0;
        resetCaretakerRoaming();
        hidingSpot = null;
        if (restoredHidden) {
            int hidingIndex = parseInt(data, "player.hiddenSpotIndex", 0,
                    room.getFurniture().size() - 1);
            hidingSpot = room.getFurniture().get(hidingIndex);
            if (!hidingSpot.isHideable()) {
                throw new IllegalArgumentException("Saved hiding spot is invalid.");
            }
            hideReturnX = parseInt(data, "player.hideReturnX", 0, BASE_VIEW_WIDTH);
            hideReturnY = parseInt(data, "player.hideReturnY", 0, BASE_VIEW_HEIGHT);
            hideReturnFacing = parseInt(data, "player.hideReturnFacing", Player.UP, Player.RIGHT);
        }
        darknessOn = restoredDarkness;
        wakeFadeStartedAtNanos = 0;
        openingSequenceActive = false;
        openingSequenceStartedAtNanos = 0;
        gameFinished = restoredFinished || health == 0;
        gameLost = restoredLost || health == 0;
        playerCaught = false;
        escapedName = restoredEscapeName;
        keys.interactPressed = false;
        keys.hidePressed = false;
        keys.dropPressed = false;
        keys.inventorySlotPressed = -1;
        menuHoverSound.stop();
        menuMusic.stop();
        state = PLAYING;
        gameplayMusic.start();
        lastAutoSaveNanos = System.nanoTime();
    }

    private String requiredProperty(Properties data, String key) {
        String value = data.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("Save data is missing " + key + ".");
        }
        return value;
    }

    private int parseInt(Properties data, String key, int minimum, int maximum) {
        try {
            int value = Integer.parseInt(requiredProperty(data, key));
            if (value < minimum || value > maximum) {
                throw new IllegalArgumentException("Save data value is out of range: " + key + ".");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Save data value is invalid: " + key + ".");
        }
    }

    private double parseDouble(Properties data, String key, double minimum, double maximum) {
        try {
            double value = Double.parseDouble(requiredProperty(data, key));
            if (Double.isNaN(value) || Double.isInfinite(value)
                    || value < minimum || value > maximum) {
                throw new IllegalArgumentException("Save data value is out of range: " + key + ".");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Save data value is invalid: " + key + ".");
        }
    }

    private boolean parseBoolean(Properties data, String key) {
        String value = requiredProperty(data, key);
        if (!"true".equals(value) && !"false".equals(value)) {
            throw new IllegalArgumentException("Save data value is invalid: " + key + ".");
        }
        return Boolean.parseBoolean(value);
    }

    public GamePanel() {
        setPreferredSize(new Dimension(BASE_VIEW_WIDTH, BASE_VIEW_HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(keys);
        menuMusic.start();
        MouseAdapter mouseHandler = new MouseAdapter() {
            public void mouseMoved(MouseEvent e) {
                updateMenuMouse(e);
            }

            public void mouseDragged(MouseEvent e) {
                updateMenuMouse(e);
            }

            public void mouseEntered(MouseEvent e) {
                updateMenuMouse(e);
            }

            public void mouseExited(MouseEvent e) {
                if ((state == MENU || state == PAUSED)
                        && menu.updateMousePosition(-1, -1, viewportWidth, viewportHeight)) {
                    repaint();
                }
                updateMenuCursor();
            }

            public void mouseClicked(MouseEvent e) {
                handleMenuMouseClick(e);
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);

        loadRoom(House.START_ROOM, null);

        timer = new Timer(16, this); // calls actionPerformed every 16 ms
        timer.start();
    }

    public void stopMusic() {
        menuMusic.stop();
        gameplayMusic.stop();
        chaseMusic.stop();
        doorOpeningSound.close();
        sprintingSound.close();
        sprintingSoundActive = false;
        searchingDrawerSound.close();
        caretakerNoticedSound.close();
        caretakerConfusedSound.close();
        caretakerFindingSound.close();
        escapeSound.close();
        heartbeatSFX.close();
        menuHoverSound.close();
        menuClickSound.close();
        noiseSystem.close();
        chaseMusicActive = false;
    }

    private void updateChaseMusic() {
        boolean threatened = state == PLAYING && !playerHidden && !playerCaught
                && caretaker != null && caretakerRoomKey.equals(currentKey)
                && (caretaker.isChasingPlayer() || caretaker.isWithinWarningRange(player));
        if (threatened == chaseMusicActive) {
            return;
        }

        chaseMusicActive = threatened;
        if (threatened) {
            gameplayMusic.stop();
            chaseMusic.start();
        } else {
            chaseMusic.stop();
            if (state == PLAYING) {
                gameplayMusic.start();
            }
        }
    }

    // Shows a new room. 'fromKey' is the room the player just left (null at the
    // start).
    public void loadRoom(String key, String fromKey) {
        currentKey = key;
        room = house.getRoom(key);
        visitedRooms.add(key);

        int col = room.getStartCol();
        int row = room.getStartRow();
        int facing = Player.DOWN;

        // ALGORITHM: LINEAR SEARCH through this room's doors to find the one that
        // leads back to the room we came from. The player appears right next to it.
        if (fromKey != null) {
            for (Door d : room.getDoors()) {
                if (!d.isExit() && d.getTargetRoom().equals(fromKey)) {
                    col = d.getSpawnCol();
                    row = d.getSpawnRow();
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
        if (caretaker != null && caretakerRoomKey.equals(key)) {
            caretaker.roam(room.getMap(), room.getFurniture(), room.getDoors());
            gameObjects.add(caretaker);
        }
        gameObjects.add(player); // last = drawn on top

        bannerTimer = 60;
    }

    // GAME LOOP: called by the Timer.
    public void actionPerformed(ActionEvent e) {
        update();
        if (state != MENU || (menuPaintFrame++ & 1) == 0) {
            repaint();
        }
    }

    private double getViewScale() {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return 0;
        }
        return Math.min((double) getWidth() / BASE_VIEW_WIDTH,
                (double) getHeight() / BASE_VIEW_HEIGHT);
    }

    private void updateMenuMouse(MouseEvent e) {
        if (state != MENU && state != PAUSED) {
            updateMenuCursor();
            return;
        }
        double scale = getViewScale();
        if (scale <= 0) {
            return;
        }
        int menuWidth = (int) Math.ceil(getWidth() / scale);
        int menuHeight = (int) Math.ceil(getHeight() / scale);
        int previousHoveredButton = menu.getHoveredButtonId();
        boolean changed = menu.updateMousePosition((int) (e.getX() / scale),
                (int) (e.getY() / scale), menuWidth, menuHeight);
        int hoveredButton = menu.getHoveredButtonId();
        if (hoveredButton >= 0 || hoveredButton == -2) {
            if (hoveredButton != previousHoveredButton) {
                menuHoverSound.play();
            }
        }
        updateMenuCursor();
        if (changed) {
            repaint();
        }
    }

    private void handleMenuMouseClick(MouseEvent e) {
        if (e.getButton() != MouseEvent.BUTTON1) {
            return;
        }
        if (state == PLAYING && openingSequenceActive) {
            requestFocusInWindow();
            advanceOpeningDialogue();
            repaint();
            return;
        }
        if (state != MENU && state != PAUSED) {
            return;
        }
        requestFocusInWindow();
        double scale = getViewScale();
        if (scale <= 0) {
            return;
        }
        int menuWidth = (int) Math.ceil(getWidth() / scale);
        int menuHeight = (int) Math.ceil(getHeight() / scale);
        int menuX = (int) (e.getX() / scale);
        int menuY = (int) (e.getY() / scale);
        menu.updateMousePosition(menuX, menuY, menuWidth, menuHeight);
        if (menu.isMouseOverButton()) {
            menuClickSound.play();
        }
        String action = menu.handleMouseClick(menuX, menuY, menuWidth, menuHeight);
        if (state == PAUSED) {
            handlePauseAction(action);
        } else {
            handleMenuAction(action);
        }
        updateMenuCursor();
        repaint();
    }

    private void updateMenuCursor() {
        Cursor desired = (state == MENU || state == PAUSED) && menu.isMouseOverButton()
                ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                : Cursor.getDefaultCursor();
        if (!desired.equals(getCursor())) {
            setCursor(desired);
        }
    }

    private void update() {

        if (state == MENU) {
            handleMenuAction(menu.update(keys));
            return;
        }

        if (state == PAUSED) {
            handlePauseAction(menu.update(keys));
            darknessOn = menu.isDarknessOn();
            clearGameplayInputs();
            return;
        }

        if (openingSequenceActive) {
            updateOpeningSequence();
            return;
        }

        if (frontExitKeypadOpen) {
            updateFrontExitKeypad();
            return;
        }

        if (puzzleDialogOpen) {
            if (keys.interactPressed || keys.backPressed) {
                keys.interactPressed = false;
                keys.backPressed = false;
                puzzleDialogOpen = false;
                activePuzzleNote = null;
                player.showMessage("Clue added to your notes.");
            }
            return;
        }

        if (keys.backPressed) {
            keys.backPressed = false;
            if (gameFinished) {
                goToMenu();
            } else {
                pauseGame();
            }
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

        if (playerCaught) {
            if (System.nanoTime() < respawnAtNanos) {
                return;
            }
            playerCaught = false;
            if (player.getHealth() == 0) {
                gameFinished = true;
                gameLost = true;
                saveGame();
                return;
            }
            wakeFadeStartedAtNanos = System.nanoTime();
            return;
        }

        if (keys.inventorySlotPressed >= 0) {
            player.selectInventorySlot(keys.inventorySlotPressed);
            keys.inventorySlotPressed = -1;
        }

        if (keys.dropPressed) {
            keys.dropPressed = false;
            Furniture droppedItem = player.dropSelectedItem();
            if (droppedItem != null) {
                room.addDroppedItem(droppedItem);
                gameObjects.add(droppedItem);
                if ("key".equals(droppedItem.getDroppedItemType())) {
                    emitNoise(NoiseSystem.Type.KEY_DROP);
                }
            }
        }

        if (playerHidden) {
            if (keys.up || keys.down || keys.left || keys.right || keys.hidePressed
                    || keys.interactPressed) {
                stopHiding();
                keys.interactPressed = false;
            }
        } else if (keys.hidePressed) {
            startHiding();
        }
        keys.hidePressed = false;
        if (playerHidden && keys.interactPressed) {
            keys.interactPressed = false;
        }

        if (keys.interactPressed && swingSelectedBat()) {
            keys.interactPressed = false;
        }
        if (keys.interactPressed && interactWithPuzzleNote()) {
            keys.interactPressed = false;
        }
        if (keys.interactPressed && interactWithGenerator()) {
            keys.interactPressed = false;
        }
        if (keys.interactPressed && useSelectedItemAtLockedDoor()) {
            keys.interactPressed = false;
        }
        if (keys.interactPressed && useSelectedItemOnCaretaker()) {
            keys.interactPressed = false;
        }

        for (GameObject obj : gameObjects) {
            if (obj != player && obj != caretaker) {
                obj.update();
            }
        }
        if (!playerHidden) {
            int previousX = player.getX();
            int previousY = player.getY();
            player.update();
            int foundFuseNumber = player.consumeFoundFuseNumber();
            if (foundFuseNumber != 0) {
                generatorPuzzle.collectFuse(foundFuseNumber);
            }
            if (player.consumeSearchedFurniture()) {
                searchingDrawerSound.playOnce();
            }
            long now = System.nanoTime();
            if (player.isRunning()
                    && (player.getX() != previousX || player.getY() != previousY)
                    && now >= nextRunningFootstepAtNanos) {
                noiseSystem.emit(NoiseSystem.Type.RUNNING_FOOTSTEP, currentKey,
                        player.getX() + player.getWidth() / 2,
                        player.getY() + player.getHeight() / 2);
                nextRunningFootstepAtNanos = now + 350_000_000L;
            }
            setSprintingSoundActive(player.isRunning()
                    && (player.getX() != previousX || player.getY() != previousY));
        } else {
            setSprintingSoundActive(false);
        }
        updateCaretaker();
        heartbeatSFX.update(caretaker, player,
                caretaker != null && caretakerRoomKey != null
                        && caretakerRoomKey.equals(currentKey));
        if (!playerHidden && caretaker != null && caretakerRoomKey != null
                && caretakerRoomKey.equals(currentKey)
                && caretaker.getBounds().intersects(player.getBounds())
                && caretaker.isChasingPlayer()) {
            player.loseHeart();
            playerCaught = true;
            setSprintingSoundActive(false);
            heartbeatSFX.stop();
            respawnAtNanos = System.nanoTime() + 2_000_000_000L;
            playerHidden = false;
            hidingSpot = null;
            Room caretakerHome = house.getRoom(House.CARETAKER_HOME_ROOM);
            caretakerRoomKey = caretakerHome.getKey();
            caretaker.enterRoom(caretakerHome.getCaretakerCol(),
                    caretakerHome.getCaretakerRow(), caretakerHome.getMap(),
                    caretakerHome.getFurniture(), caretakerHome.getDoors(), null);
            loadRoom(House.START_ROOM, null);
            updateChaseMusic();
            saveGame();
            keys.interactPressed = false;
            keys.hidePressed = false;
            return;
        }
        updateChaseMusic();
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
        if (System.nanoTime() - lastAutoSaveNanos >= 2_000_000_000L) {
            lastAutoSaveNanos = System.nanoTime();
            saveGame();
        }
    }

    private void advanceOpeningDialogue() {
        long now = System.nanoTime();
        if (!openingSequenceActive || now < openingDialoguePanelStartedAtNanos) {
            return;
        }

        String line = OPENING_DIALOGUE[openingDialogueLineIndex];
        long elapsed = Math.max(0, now - openingDialogueLineStartedAtNanos);
        int visibleCharacters = (int) Math.min(line.length(),
                elapsed / OPENING_TEXT_CHARACTER_NANOS);
        if (!openingDialogueLineRevealed && visibleCharacters < line.length()) {
            openingDialogueLineRevealed = true;
            return;
        }

        if (openingDialogueLineIndex + 1 < OPENING_DIALOGUE.length) {
            openingDialogueLineIndex++;
            openingDialogueLineStartedAtNanos = now;
            openingDialogueLineRevealed = false;
            return;
        }

        openingSequenceActive = false;
        openingSequenceStartedAtNanos = 0;
        wakeFadeStartedAtNanos = 0;
        clearGameplayInputs();
        keys.backPressed = false;
        keys.confirmPressed = false;
        player.showMessage("Objective: Explore the room and find a way out.", 300);
    }

    private void updateOpeningSequence() {
        boolean advance = keys.advancePressed || keys.interactPressed || keys.backPressed;
        clearGameplayInputs();
        keys.backPressed = false;
        keys.confirmPressed = false;
        keys.menuUp = false;
        keys.menuDown = false;
        if (advance) {
            advanceOpeningDialogue();
        }
    }

    private void handleMenuAction(String action) {
        if (action.equals("new_game_male")) {
            startGame("male");
        } else if (action.equals("new_game_female")) {
            startGame("female");
        } else if (action.equals("load")) {
            loadGame();
        } else if (action.equals("quit")) {
            stopMusic();
            System.exit(0);
        }
        updateMenuCursor();
    }

    private void handlePauseAction(String action) {
        darknessOn = menu.isDarknessOn();
        if (action.equals("resume")) {
            resumeGame();
        } else if (action.equals("pause_quit")) {
            goToMenu();
        }
    }

    private void startHiding() {
        Rectangle reach = new Rectangle(player.getX() - 28, player.getY() - 28,
                player.getWidth() + 56, player.getHeight() + 56);
        Furniture nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Furniture item : room.getFurniture()) {
            if (!item.isHideable() || !reach.intersects(item.getBounds())) {
                continue;
            }
            double dx = item.getX() + item.getWidth() / 2.0
                    - (player.getX() + player.getWidth() / 2.0);
            double dy = item.getY() + item.getHeight() / 2.0
                    - (player.getY() + player.getHeight() / 2.0);
            double distance = dx * dx + dy * dy;
            if (distance < nearestDistance) {
                nearest = item;
                nearestDistance = distance;
            }
        }
        if (nearest == null) {
            player.showMessage("Move closer to a hiding spot.");
            return;
        }

        hidingSpot = nearest;
        hideReturnX = player.getX();
        hideReturnY = player.getY();
        hideReturnFacing = player.getFacing();
        player.setX(nearest.getX() + (nearest.getWidth() - player.getWidth()) / 2);
        player.setY(nearest.getY() + 13);
        player.setFacingDirection(Player.DOWN);
        playerHidden = true;
        hideSearchUntilNanos = 0;
        resetCaretakerRoaming();
    }

    private void stopHiding() {
        playerHidden = false;
        hideSearchUntilNanos = 0;
        resetCaretakerRoaming();
        hidingSpot = null;
        player.setX(hideReturnX);
        player.setY(hideReturnY);
        player.setFacingDirection(hideReturnFacing);
    }

    private void updateCaretaker() {
        if (caretaker == null) {
            return;
        }

        if (caretaker.isStunned()) {
            caretakerNoticedSound.stop();
        }

        long now = System.nanoTime();
        if (caretakerRoomKey.equals(currentKey)) {
            caretaker.updatePlayerDetection(player, playerHidden, hidingSpot);
            if (caretaker.isInvestigating() || caretaker.isChasingPlayer()) {
                caretaker.update();
                playCaretakerSounds();
                return;
            }
        }
        String destination = currentKey;
        boolean searchingHidingRoom = playerHidden
                && (hideSearchUntilNanos == 0 || now < hideSearchUntilNanos);
        if (playerHidden && !searchingHidingRoom) {
            if (caretakerRoamDestination == null) {
                caretakerRoamDestination = chooseCaretakerRoamDestination();
            }
            if (caretakerRoomKey.equals(caretakerRoamDestination)) {
                if (caretakerRoamUntilNanos == 0) {
                    caretakerRoamUntilNanos = now + CARETAKER_ROOM_ROAM_DURATION_NANOS;
                } else if (now >= caretakerRoamUntilNanos) {
                    caretakerRoamDestination = chooseCaretakerRoamDestination();
                    caretakerRoamUntilNanos = 0;
                }
            }
            destination = caretakerRoamDestination;
        } else if (!playerHidden) {
            Room caretakerRoom = house.getRoom(caretakerRoomKey);
            int caretakerCenterX = caretaker.getX() + caretaker.getWidth() / 2;
            int caretakerCenterY = caretaker.getY() + caretaker.getHeight() / 2;
            if (caretakerRoomKey.equals(currentKey)
                    && noiseSystem.canHear(caretakerRoomKey,
                            caretakerCenterX, caretakerCenterY, now)) {
                caretaker.setChaseTarget(player, caretakerRoom.getMap(),
                        caretakerRoom.getFurniture(), caretakerRoom.getDoors());
                caretaker.update();
                playCaretakerSounds();
                return;
            }
            if (caretakerRoamDestination == null) {
                caretakerRoamDestination = chooseCaretakerRoamDestination();
            }
            if (caretakerRoomKey.equals(caretakerRoamDestination)) {
                if (caretakerRoamUntilNanos == 0) {
                    caretakerRoamUntilNanos = now + CARETAKER_ROOM_ROAM_DURATION_NANOS;
                } else if (now >= caretakerRoamUntilNanos) {
                    caretakerRoamDestination = chooseCaretakerRoamDestination();
                    caretakerRoamUntilNanos = 0;
                }
            }
            destination = caretakerRoamDestination;
        }
        if (caretakerRoomKey.equals(destination)) {
            Room caretakerRoom = house.getRoom(caretakerRoomKey);
            if (playerHidden) {
                if (searchingHidingRoom) {
                    if (hideSearchUntilNanos == 0) {
                        hideSearchUntilNanos = now + HIDE_SEARCH_DURATION_NANOS;
                    }
                } else {
                    if (caretakerRoamUntilNanos == 0) {
                        caretakerRoamUntilNanos = now + CARETAKER_ROOM_ROAM_DURATION_NANOS;
                    }
                }
                caretaker.roam(caretakerRoom.getMap(), caretakerRoom.getFurniture(),
                        caretakerRoom.getDoors());
            } else {
                caretaker.roam(caretakerRoom.getMap(), caretakerRoom.getFurniture(),
                        caretakerRoom.getDoors());
            }
            return;
        }

        String nextRoomKey = getNextRoomOnRoute(caretakerRoomKey, destination);
        if (nextRoomKey == null) {
            caretakerRoamDestination = null;
            caretakerRoamUntilNanos = 0;
            return;
        }
        Room caretakerRoom = house.getRoom(caretakerRoomKey);
        Door exitDoor = findDoorTo(caretakerRoom, nextRoomKey);
        if (exitDoor == null) {
            throw new IllegalStateException("Room route has no matching door.");
        }
        int targetX = exitDoor.getSpawnCol() * TileMap.TILE_SIZE + TileMap.TILE_SIZE / 2;
        int targetY = exitDoor.getSpawnRow() * TileMap.TILE_SIZE + TileMap.TILE_SIZE / 2;
        caretaker.setChaseTarget(targetX, targetY,
                caretakerRoom.getMap(), caretakerRoom.getFurniture(),
                caretakerRoom.getDoors());
        caretaker.update();

        Rectangle doorApproach = new Rectangle(targetX - 10, targetY - 10, 20, 20);
        if (caretaker.getBounds().intersects(doorApproach)) {
            Room nextRoom = house.getRoom(nextRoomKey);
            Door entryDoor = findDoorTo(nextRoom, caretakerRoomKey);
            if (entryDoor == null) {
                throw new IllegalStateException("Room route has no matching entry door.");
            }
            boolean wasInPlayerRoom = caretakerRoomKey.equals(currentKey);
            caretakerRoomKey = nextRoomKey;
            if (wasInPlayerRoom && !caretakerRoomKey.equals(currentKey)) {
                gameObjects.remove(caretaker);
            }
            caretaker.enterRoom(entryDoor.getSpawnCol(), entryDoor.getSpawnRow(),
                    nextRoom.getMap(), nextRoom.getFurniture(), nextRoom.getDoors(), null);
            if (nextRoomKey.equals(currentKey) && !gameObjects.contains(caretaker)) {
                gameObjects.add(caretaker);
            }
        }
    }

    private void playCaretakerSounds() {
        if (caretaker.consumePlayerDetectedEvent() && !caretaker.isStunned()) {
            caretakerNoticedSound.playOnce();
        }
        if (caretaker.consumePlayerHidEvent()) {
            caretakerConfusedSound.playOnce();
        }
        if (caretaker.consumeInvestigationSearchStartedEvent()) {
            caretakerFindingSound.playOnce();
        }
    }

    private String chooseCaretakerRoamDestination() {
        if (caretakerRoamDestinationIndex >= caretakerRoamDestinations.size()) {
            caretakerRoamDestinations.clear();
            for (String roomKey : House.getRoomKeys()) {
                if (roomKey.equals(caretakerRoomKey)
                        || getNextRoomOnRoute(caretakerRoomKey, roomKey) != null) {
                    caretakerRoamDestinations.add(roomKey);
                }
            }
            Collections.shuffle(caretakerRoamDestinations);
            if (caretakerRoamDestinations.size() > 1
                    && caretakerRoamDestinations.get(0).equals(caretakerRoomKey)) {
                Collections.swap(caretakerRoamDestinations, 0, 1);
            }
            caretakerRoamDestinationIndex = 0;
        }
        return caretakerRoamDestinations.get(caretakerRoamDestinationIndex++);
    }

    private void resetCaretakerRoaming() {
        caretakerRoamDestination = null;
        caretakerRoamUntilNanos = 0;
        caretakerRoamDestinations.clear();
        caretakerRoamDestinationIndex = 0;
    }

    private String getNextRoomOnRoute(String start, String destination) {
        ArrayList<String> queue = new ArrayList<String>();
        HashMap<String, String> previous = new HashMap<String, String>();
        queue.add(start);
        previous.put(start, start);
        for (int i = 0; i < queue.size(); i++) {
            String roomKey = queue.get(i);
            if (roomKey.equals(destination)) {
                break;
            }
            Room currentRoom = house.getRoom(roomKey);
            for (Door door : currentRoom.getDoors()) {
                String neighbor = door.getTargetRoom();
                if (door.isExit() || door.isLocked() || previous.containsKey(neighbor)) {
                    continue;
                }
                previous.put(neighbor, roomKey);
                queue.add(neighbor);
            }
        }
        if (!previous.containsKey(destination)) {
            return null;
        }
        String next = destination;
        while (!previous.get(next).equals(start)) {
            next = previous.get(next);
        }
        return next;
    }

    private Door findDoorTo(Room source, String targetRoom) {
        for (Door door : source.getDoors()) {
            if (!door.isExit() && targetRoom.equals(door.getTargetRoom())) {
                return door;
            }
        }
        return null;
    }

    private void showNextKeyHint() {
        if (keyHintIndex < roomKeyHints.size()) {
            player.showMessage(roomKeyHints.get(keyHintIndex++), 90);
            keyHintTimer = 90;
        }
    }

    private int countPuzzleNotes(ArrayList<Furniture> furniture) {
        int count = 0;
        for (Furniture item : furniture) {
            if (item.isPuzzleNote()) {
                count++;
            }
        }
        return count;
    }

    private int countHiddenFuseContainers(ArrayList<Furniture> furniture) {
        int count = 0;
        for (Furniture item : furniture) {
            if (item.getFuseNumber() != 0) {
                count++;
            }
        }
        return count;
    }

    private Furniture findNearestPuzzleNote() {
        Rectangle reach = new Rectangle(player.getX() - 18, player.getY() - 18,
                player.getWidth() + 36, player.getHeight() + 36);
        Furniture nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Furniture item : room.getFurniture()) {
            if (!item.isPuzzleNote() || !reach.intersects(item.getBounds())) {
                continue;
            }
            double dx = item.getX() + item.getWidth() / 2.0
                    - (player.getX() + player.getWidth() / 2.0);
            double dy = item.getY() + item.getHeight() / 2.0
                    - (player.getY() + player.getHeight() / 2.0);
            double distance = dx * dx + dy * dy;
            if (distance < nearestDistance) {
                nearest = item;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private boolean interactWithPuzzleNote() {
        Furniture note = findNearestPuzzleNote();
        if (note == null) {
            return false;
        }
        note.discoverPuzzleNote();
        setSprintingSoundActive(false);
        activePuzzleNote = note;
        puzzleDialogOpen = true;
        return true;
    }

    private boolean interactWithGenerator() {
        Furniture generator = findNearestGenerator();
        if (generator == null) {
            return false;
        }
        if (generatorPuzzle.isPowered()) {
            player.showMessage("The generator is running. The Garage Exit has power.");
            return true;
        }

        Player.InventoryItem selected = player.getSelectedInventoryItem();
        if (selected != null && selected.isFuse()) {
            int fuseNumber = selected.getFuseNumber();
            if (!generatorPuzzle.installFuse(fuseNumber)) {
                player.showMessage("Fuse " + fuseNumber + " cannot be installed.");
                return true;
            }
            player.consumeFuse(fuseNumber);
            if (generatorPuzzle.getInstalledFusesMask()
                    == GeneratorPuzzle.ALL_FUSES_MASK) {
                player.showMessage("All three fuses are installed. Press E to start the generator.");
            } else {
                player.showMessage("Fuse " + fuseNumber + " installed.");
            }
            return true;
        }

        if (generatorPuzzle.getInstalledFusesMask()
                == GeneratorPuzzle.ALL_FUSES_MASK) {
            if (generatorPuzzle.activate()) {
                house.unlockDoor(House.KITCHEN_GARAGE_EXIT_DOOR_ID);
                player.showMessage(
                        "By grace and trial, the freedom of two divergent roads "
                                + "is now yours to claim.",
                        420);
            }
        } else {
            player.showMessage("Select a fuse and press E to install it.");
        }
        return true;
    }

    private Furniture findNearestGenerator() {
        Rectangle reach = new Rectangle(player.getX() - 18, player.getY() - 18,
                player.getWidth() + 36, player.getHeight() + 36);
        Furniture nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Furniture item : room.getFurniture()) {
            if (!item.isGenerator() || !reach.intersects(item.getBounds())) {
                continue;
            }
            double dx = item.getX() + item.getWidth() / 2.0
                    - (player.getX() + player.getWidth() / 2.0);
            double dy = item.getY() + item.getHeight() / 2.0
                    - (player.getY() + player.getHeight() / 2.0);
            double distance = dx * dx + dy * dy;
            if (distance < nearestDistance) {
                nearest = item;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private int getDiscoveredPuzzlePaperCount() {
        int count = 0;
        for (String roomKey : House.getRoomKeys()) {
            for (Furniture item : house.getRoom(roomKey).getFurniture()) {
                if (item.isScratchedPaper() && item.isPuzzleDiscovered()) {
                    count++;
                }
            }
        }
        return count;
    }

    private void updateFrontExitKeypad() {
        if (frontExitWrongPinUntilNanos != 0
                && System.nanoTime() >= frontExitWrongPinUntilNanos) {
            frontExitWrongPinUntilNanos = 0;
            frontExitKeypadStatus = "Enter 4-digit PIN";
        }

        if (keys.interactPressed) {
            keys.interactPressed = false;
            frontExitKeypadOpen = false;
            frontExitPin = "";
            frontExitKeypadStatus = "Enter 4-digit PIN";
            frontExitWrongPinUntilNanos = 0;
            return;
        }

        if (keys.backPressed) {
            keys.backPressed = false;
            frontExitKeypadOpen = false;
            frontExitPin = "";
            return;
        }

        if (keys.keypadDigitPressed >= 0) {
            if (frontExitPin.length() < 4) {
                frontExitPin += Integer.toString(keys.keypadDigitPressed);
            }
            keys.keypadDigitPressed = -1;
        }
        if (keys.keypadBackspacePressed) {
            if (!frontExitPin.isEmpty()) {
                frontExitPin = frontExitPin.substring(0, frontExitPin.length() - 1);
            }
            keys.keypadBackspacePressed = false;
        }
        if (keys.keypadEnterPressed) {
            keys.keypadEnterPressed = false;
            if (House.FRONT_EXIT_CODE.equals(frontExitPin)) {
                house.unlockDoor(House.FRONT_EXIT_DOOR_ID);
                emitNoise(NoiseSystem.Type.DOOR_UNLOCK);
                frontExitKeypadOpen = false;
                frontExitPin = "";
                player.showMessage("The front exit keypad accepts the PIN.");
            } else {
                frontExitKeypadStatus = frontExitPin.length() == 4
                        ? "Wrong PIN" : "Enter 4-digit PIN";
                frontExitPin = "";
                if ("Wrong PIN".equals(frontExitKeypadStatus)) {
                    frontExitWrongPinUntilNanos = System.nanoTime() + 1_000_000_000L;
                }
            }
        }
    }

    private void drawFrontExitKeypad(Graphics2D g) {
        int panelWidth = 480;
        int panelHeight = 395;
        int panelX = viewportWidth / 2 - panelWidth / 2;
        int panelY = viewportHeight / 2 - panelHeight / 2;

        g.setColor(new Color(0, 0, 0, 190));
        g.fillRect(0, 0, viewportWidth, viewportHeight);
        if (frontExitKeypadImage != null) {
            g.drawImage(frontExitKeypadImage, panelX, panelY,
                    panelWidth, panelHeight, null);
        }

        g.setFont(GameFont.get(Font.BOLD, 36));
        g.setColor(new Color(57, 255, 74));
        FontMetrics digitsFont = g.getFontMetrics();
        String display = frontExitPin.isEmpty()
                ? "0000" : (frontExitPin + "0000").substring(0, 4);
        int[] digitXs = { panelX + 132, panelX + 198, panelX + 264, panelX + 330 };
        int digitY = panelY + 160;
        for (int i = 0; i < display.length(); i++) {
            String digit = display.substring(i, i + 1);
            int digitX = digitXs[i] - digitsFont.stringWidth(digit) / 2;
            g.drawString(digit, digitX, digitY);
        }

        if ("Wrong PIN".equals(frontExitKeypadStatus)) {
            g.setFont(GameFont.get(Font.BOLD, 18));
            g.setColor(new Color(255, 190, 90));
            FontMetrics statusFont = g.getFontMetrics();
            g.drawString("Wrong PIN",
                    panelX + panelWidth / 2 - statusFont.stringWidth("Wrong PIN") / 2,
                    panelY + panelHeight - 24);
        }
    }

    private boolean hasDiscoveredShapeGuide() {
        for (Furniture item : house.getRoom(House.START_ROOM).getFurniture()) {
            if (item.isShapeGuide() && item.isPuzzleDiscovered()) {
                return true;
            }
        }
        return false;
    }

    private void enterFirstExitCode() {
        if (!hasDiscoveredShapeGuide()) {
            player.showMessage("Find the shape guide in the Master Bedroom.");
            return;
        }
        int foundPapers = getDiscoveredPuzzlePaperCount();
        if (foundPapers < House.PUZZLE_PAPER_COUNT) {
            player.showMessage("Find all scratched papers first (" + foundPapers + "/"
                    + House.PUZZLE_PAPER_COUNT + ").");
            return;
        }

        puzzleDialogOpen = true;
        String code;
        try {
            code = JOptionPane.showInputDialog(this,
                    "Use the shape order and the shape-to-number papers.",
                    "Back Exit Padlock", JOptionPane.QUESTION_MESSAGE);
        } finally {
            puzzleDialogOpen = false;
        }
        if (code == null) {
            return;
        }
        code = code.trim();
        if (!code.matches("[0-9]{4}")) {
            player.showMessage("Enter a 4-digit number.");
        } else if (House.PUZZLE_EXIT_CODE.equals(code)) {
            house.unlockDoor(House.PUZZLE_EXIT_DOOR_ID);
            emitNoise(NoiseSystem.Type.DOOR_UNLOCK);
            player.showMessage("The padlock clicks open.");
        } else {
            player.showMessage("That number does not fit the padlock.");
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

            if (House.PUZZLE_EXIT_DOOR_ID.equals(d.getDoorId())) {
                enterFirstExitCode();
                return true;
            }
            if (House.FRONT_EXIT_DOOR_ID.equals(d.getDoorId())) {
                if (!generatorPuzzle.isPowered()) {
                    player.showMessage("The Front Exit keypad has no power. Restore the generator.");
                    return true;
                }
                frontExitPin = "";
                frontExitKeypadStatus = "Enter 4-digit PIN";
                frontExitKeypadOpen = true;
                return true;
            }
            if (House.KITCHEN_GARAGE_EXIT_DOOR_ID.equals(d.getDoorId())
                    && !generatorPuzzle.isPowered()) {
                player.showMessage("The Garage Exit has no power. Restore the generator.");
                return true;
            }

            Player.InventoryItem selected = player.getSelectedInventoryItem();
            if (selected == null) {
                player.showMessage("Select a key from your inventory first.");
            } else if (selected.isDoorKey() && selected.getDoorId().equals(d.getDoorId())) {
                player.playKeyPoint(d.getFacingTowardDoor());
                house.unlockDoor(d.getDoorId());
                emitNoise(NoiseSystem.Type.DOOR_UNLOCK);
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

    private boolean swingSelectedBat() {
        Player.InventoryItem selected = player.getSelectedInventoryItem();
        if (selected == null || !selected.isBaseballBat()) {
            return false;
        }

        boolean nearCaretaker = isNearCaretaker();
        player.playBatSwing();
        if (nearCaretaker) {
            caretaker.stun();
            caretakerNoticedSound.stop();
            player.showMessage("The caretaker is stunned for "
                    + Caretaker.STUN_DURATION_SECONDS + " seconds.");
        } else {
            player.showMessage("You swing the baseball bat.");
        }
        return true;
    }

    private boolean useSelectedItemOnCaretaker() {
        if (!isNearCaretaker()) {
            return false;
        }
        player.showMessage("Select the baseball bat to hit the caretaker.");
        return true;
    }

    private boolean isNearCaretaker() {
        if (caretaker == null || !caretakerRoomKey.equals(currentKey)) {
            return false;
        }
        Rectangle reach = new Rectangle(player.getX() - 14, player.getY() - 14,
                player.getWidth() + 28, player.getHeight() + 28);
        return reach.intersects(caretaker.getBounds());
    }

    private void emitNoise(NoiseSystem.Type type) {
        noiseSystem.emit(type, currentKey,
                player.getX() + player.getWidth() / 2,
                player.getY() + player.getHeight() / 2);
    }

    private void setSprintingSoundActive(boolean active) {
        if (sprintingSoundActive == active) {
            return;
        }
        sprintingSoundActive = active;
        if (active) {
            sprintingSound.startLoop();
        } else {
            sprintingSound.stop();
        }
    }

    // Is the player walking through a door?
    private void checkDoors() {
        for (Door d : room.getDoors()) {
            if (player.getBounds().intersects(d.getBounds())) {
                if (d.isLocked()) {
                    if (player.getMessage().equals("")) {
                        if (House.FRONT_EXIT_DOOR_ID.equals(d.getDoorId())
                                && !generatorPuzzle.isPowered()) {
                            player.showMessage("The Front Exit keypad has no power.");
                        } else if (House.KITCHEN_GARAGE_EXIT_DOOR_ID.equals(d.getDoorId())
                                && !generatorPuzzle.isPowered()) {
                            player.showMessage("The Garage Exit has no power.");
                        } else {
                            player.showMessage(House.PUZZLE_EXIT_DOOR_ID.equals(d.getDoorId())
                                    ? "Press E to enter the Back Exit code."
                                    : House.FRONT_EXIT_DOOR_ID.equals(d.getDoorId())
                                    ? "Press E to use the Front Exit keypad."
                                    : "Select its key, then press E to unlock this door.");
                        }
                    }
                } else if (d.isExit()) {
                    setSprintingSoundActive(false);
                    doorOpeningSound.playOnce();
                    escapeSound.playOnce();
                    heartbeatSFX.stop();
                    gameFinished = true;
                    escapedName = d.getExitName();
                    saveGame();
                } else {
                    setSprintingSoundActive(false);
                    doorOpeningSound.playOnce();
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
        long openingElapsed = openingSequenceActive
                ? Math.max(0, System.nanoTime() - openingSequenceStartedAtNanos)
                : 0;
        if (openingSequenceActive && openingElapsed < OPENING_DIZZY_DURATION_NANOS) {
            drawDizzyWorld(g2, offsetX, offsetY, openingElapsed);
        }
        drawWorldScene(g2, offsetX, offsetY, openingElapsed);

        boolean caretakerPresent = caretaker != null && caretakerRoomKey != null
                && caretakerRoomKey.equals(currentKey);
        if (darknessOn) {
            if (player.hasFlashlight() && player.isFlashlightOn() || caretakerPresent) {
                drawDarkness(g2, offsetX, offsetY);
            } else {
                drawBlackout(g2);
            }
        }
        if (state == PLAYING && !openingSequenceActive) {
            drawCaretakerWarning(g2);
        }

        if (!openingSequenceActive) {
            drawHud(g2); // 4. portrait, hearts, inventory slots
            drawPuzzleClues(g2);
            drawMessage(g2); // 5. messages from the player
            drawBanner(g2); // 6. room name
        }
        if (playerCaught) {
            drawCaught(g2);
        } else if (gameFinished) {
            drawFinished(g2);
        }
        if (state == PAUSED) {
            menu.drawPause(g2, viewportWidth, viewportHeight);
        }
        drawWakeFade(g2);
        if (openingSequenceActive) {
            drawOpeningDialogue(g2);
        }
        if (puzzleDialogOpen && activePuzzleNote != null) {
            drawPuzzlePaperOverlay(g2, activePuzzleNote);
        }
        if (frontExitKeypadOpen) {
            drawFrontExitKeypad(g2);
        }
        g2.dispose();
    }

    private void drawWorldScene(Graphics2D graphics, int offsetX, int offsetY,
            long openingElapsed) {
        Graphics2D world = (Graphics2D) graphics.create();
        world.translate(offsetX, offsetY);
        room.getMap().draw(world);
        if (playerHidden && hidingSpot != null) {
            for (GameObject obj : gameObjects) {
                if (obj != player && obj != hidingSpot) {
                    obj.draw(world);
                }
            }
            int spriteTop = player.getY() + player.getHeight()
                    - GameObject.CHARACTER_SIZE * 15 / 16;
            Graphics2D peekGraphics = (Graphics2D) world.create();
            peekGraphics.clip(new Rectangle(player.getX(), spriteTop, player.getWidth(), 30));
            player.draw(peekGraphics);
            peekGraphics.dispose();
            hidingSpot.draw(world);
        } else {
            for (GameObject obj : gameObjects) {
                if (obj == player && openingSequenceActive
                        && openingElapsed < OPENING_LYING_POSE_NANOS) {
                    drawPlayerWaking(world, openingElapsed);
                } else {
                    obj.draw(world);
                }
            }
        }
        drawGeneratorStatus(world);
        drawInteractPrompt(world);
        world.dispose();
    }

    private void drawGeneratorStatus(Graphics2D g) {
        if (!"electrical".equals(currentKey)) {
            return;
        }
        for (Furniture item : room.getFurniture()) {
            if (!item.isGenerator()) {
                continue;
            }
            int panelX = item.getX();
            int panelY = item.getY();
            int slotY = panelY + 11;
            int slotSize = 14;
            int installedMask = generatorPuzzle.getInstalledFusesMask();
            for (int fuseNumber = 1; fuseNumber <= GeneratorPuzzle.FUSE_COUNT;
                    fuseNumber++) {
                int slotX = panelX + 10 + (fuseNumber - 1) * 21;
                g.setColor(new Color(18, 20, 24));
                g.fillRect(slotX, slotY, slotSize, slotSize);
                g.setColor(new Color(176, 151, 94));
                g.drawRect(slotX, slotY, slotSize - 1, slotSize - 1);
                if ((installedMask & (1 << (fuseNumber - 1))) != 0) {
                    Image fuseImage = AssetLoader.load("images/items/fuse.png");
                    g.drawImage(fuseImage, slotX + 2, slotY + 2,
                            slotSize - 4, slotSize - 4, null);
                }
            }

            int leverX = panelX + item.getWidth() - 18;
            int leverY = panelY + 12;
            g.setColor(new Color(28, 28, 32));
            g.fillRoundRect(leverX - 4, leverY - 3, 12, 26, 3, 3);
            g.setColor(generatorPuzzle.isPowered()
                    ? new Color(91, 208, 122) : new Color(198, 72, 66));
            g.fillOval(leverX - 2, generatorPuzzle.isPowered()
                    ? leverY + 13 : leverY, 8, 8);
            return;
        }
    }

    private void drawDizzyWorld(Graphics2D graphics, int offsetX, int offsetY,
            long elapsed) {
        float progress = 1f - (float) elapsed / OPENING_DIZZY_DURATION_NANOS;
        Graphics2D dizzy = (Graphics2D) graphics.create();
        dizzy.setComposite(AlphaComposite.SrcOver.derive(0.18f * progress));
        dizzy.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double wobble = Math.sin(elapsed / 120_000_000.0) * 0.018 * progress;
        double driftX = Math.sin(elapsed / 170_000_000.0) * 5 * progress;
        dizzy.translate(viewportWidth / 2.0 + driftX, viewportHeight / 2.0);
        dizzy.rotate(wobble);
        dizzy.translate(-viewportWidth / 2.0, -viewportHeight / 2.0);
        drawWorldScene(dizzy, offsetX, offsetY, elapsed);
        dizzy.dispose();
    }

    private void drawPlayerWaking(Graphics2D graphics, long elapsed) {
        double progress = Math.min(1.0, (double) elapsed / OPENING_LYING_POSE_NANOS);
        double angle = Math.PI / 2 * (1.0 - progress);
        double centerX = player.getX() + player.getWidth() / 2.0;
        double centerY = player.getY() + player.getHeight() / 2.0 - 8;
        Graphics2D waking = (Graphics2D) graphics.create();
        waking.rotate(angle, centerX, centerY);
        player.draw(waking);
        waking.dispose();
    }

    private void drawOpeningDialogue(Graphics2D graphics) {
        long now = System.nanoTime();
        if (now < openingDialoguePanelStartedAtNanos) {
            return;
        }

        float progress = Math.min(1f, (float) (now - openingDialoguePanelStartedAtNanos)
                / OPENING_DIALOGUE_SLIDE_NANOS);
        int totalWidth = Math.min(650, viewportWidth - 24);
        int portraitSize = Math.min(136, totalWidth / 4);
        int panelX = (viewportWidth - totalWidth) / 2;
        int slideY = Math.round((1f - progress) * 28);
        int portraitY = viewportHeight - 28 - portraitSize + slideY;
        int dialogueX = panelX + portraitSize - 1;
        int dialogueY = portraitY + 9;
        int dialogueHeight = portraitSize - 18;
        int dialogueWidth = totalWidth - portraitSize + 1;

        Graphics2D ui = (Graphics2D) graphics.create();
        ui.setComposite(AlphaComposite.SrcOver.derive(progress));
        ui.setColor(new Color(0, 0, 0, 110));
        ui.fillRect(panelX + 6, portraitY + 7, totalWidth, portraitSize);

        ui.setColor(new Color(14, 20, 34, 248));
        ui.fillRect(dialogueX, dialogueY, dialogueWidth, dialogueHeight);
        ui.setColor(new Color(199, 157, 83));
        ui.drawRect(dialogueX, dialogueY, dialogueWidth - 1, dialogueHeight - 1);

        ui.setColor(new Color(25, 32, 45));
        ui.fillRect(panelX, portraitY, portraitSize, portraitSize);
        ui.setColor(new Color(222, 181, 104));
        ui.drawRect(panelX, portraitY, portraitSize - 1, portraitSize - 1);
        Image portrait = player.getPortrait();
        if (portrait != null) {
            int faceSize = portraitSize - 20;
            ui.drawImage(portrait, panelX + 10, portraitY + 10,
                    faceSize, faceSize, null);
        }

        ui.setFont(GameFont.get(Font.BOLD, 15));
        ui.setColor(new Color(226, 190, 118));
        ui.drawString("YOU", dialogueX + 22, dialogueY + 23);
        ui.setColor(new Color(117, 129, 151));
        ui.drawLine(dialogueX + 22, dialogueY + 31,
                dialogueX + dialogueWidth - 20, dialogueY + 31);

        String line = OPENING_DIALOGUE[openingDialogueLineIndex];
        long lineElapsed = Math.max(0, now - openingDialogueLineStartedAtNanos);
        int visibleCharacters = openingDialogueLineRevealed ? line.length()
                : (int) Math.min(line.length(), lineElapsed / OPENING_TEXT_CHARACTER_NANOS);
        drawWrappedDialogueText(ui, line.substring(0, visibleCharacters),
                dialogueX + 22, dialogueY + 55, dialogueWidth - 44);

        ui.setFont(GameFont.get(Font.PLAIN, 12));
        ui.setColor(new Color(192, 177, 143));
        String prompt = "E / SPACE / CLICK  -  CONTINUE";
        FontMetrics promptMetrics = ui.getFontMetrics();
        ui.drawString(prompt, dialogueX + dialogueWidth - promptMetrics.stringWidth(prompt) - 16,
                dialogueY + dialogueHeight - 12);
        ui.dispose();
    }

    private void drawWrappedDialogueText(Graphics2D graphics, String text,
            int x, int y, int maxWidth) {
        graphics.setFont(GameFont.get(Font.PLAIN, 18));
        graphics.setColor(new Color(244, 241, 231));
        FontMetrics metrics = graphics.getFontMetrics();
        StringBuilder row = new StringBuilder();
        int rowNumber = 0;
        for (String word : text.split(" ")) {
            String candidate = row.length() == 0 ? word : row + " " + word;
            if (row.length() > 0 && metrics.stringWidth(candidate) > maxWidth) {
                graphics.drawString(row.toString(), x, y + rowNumber++ * 21);
                row.setLength(0);
                row.append(word);
            } else {
                if (row.length() > 0) {
                    row.append(' ');
                }
                row.append(word);
            }
        }
        if (row.length() > 0 && rowNumber < 2) {
            graphics.drawString(row.toString(), x, y + rowNumber * 21);
        }
    }

    private void drawPuzzlePaperOverlay(Graphics2D g, Furniture note) {
        g.setColor(new Color(8, 8, 18, 190));
        g.fillRect(0, 0, viewportWidth, viewportHeight);

        int panelWidth = Math.min(390, viewportWidth - 32);
        int panelHeight = Math.min(300, viewportHeight - 32);
        int panelX = (viewportWidth - panelWidth) / 2;
        int panelY = (viewportHeight - panelHeight) / 2;

        g.setColor(new Color(0, 0, 0, 110));
        g.fillRect(panelX + 8, panelY + 8, panelWidth, panelHeight);
        g.setColor(new Color(55, 39, 34));
        g.fillRect(panelX - 4, panelY - 4, panelWidth + 8, panelHeight + 8);
        g.setColor(new Color(224, 199, 147));
        g.fillRect(panelX, panelY, panelWidth, panelHeight);
        g.setColor(new Color(80, 57, 48));
        g.drawRect(panelX + 5, panelY + 5, panelWidth - 11, panelHeight - 11);

        g.setColor(new Color(191, 157, 106));
        for (int lineY = panelY + 72; lineY < panelY + panelHeight - 34; lineY += 30) {
            g.drawLine(panelX + 18, lineY, panelX + panelWidth - 18, lineY);
        }

        g.setFont(GameFont.get(Font.BOLD, 15));
        g.setColor(new Color(111, 53, 47));
        g.drawString(note.isShapeGuide() ? "MASTER BEDROOM - FIELD GUIDE"
                : note.isTextClue() ? "FIELD NOTE"
                : "FIELD NOTE - " + String.format("%02d", getDiscoveredPuzzlePaperCount()),
                panelX + 22, panelY + 30);
        g.setColor(new Color(102, 75, 58));
        g.drawLine(panelX + 22, panelY + 40, panelX + panelWidth - 22, panelY + 40);

        if (note.isShapeGuide()) {
            drawShapeGuidePaper(g, note, panelX, panelY, panelWidth);
        } else if (note.isTextClue()) {
            drawTextCluePaper(g, note, panelX, panelY, panelWidth, panelHeight);
        } else {
            drawShapeCluePaper(g, note, panelX, panelY, panelWidth, panelHeight);
        }

        g.setColor(new Color(84, 55, 47));
        g.setFont(GameFont.get(Font.BOLD, 14));
        drawCentered(g, "E / ESC  -  CLOSE", panelY + panelHeight - 17);
    }

    private void drawTextCluePaper(Graphics2D g, Furniture note,
            int panelX, int panelY, int panelWidth, int panelHeight) {
        g.setColor(new Color(92, 72, 54));
        g.setFont(GameFont.get(Font.BOLD, 17));
        String[] words = note.getPuzzleNoteText().split(" ");
        StringBuilder line = new StringBuilder();
        int lineY = panelY + 92;
        int maxWidth = panelWidth - 44;
        FontMetrics metrics = g.getFontMetrics();
        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && metrics.stringWidth(candidate) > maxWidth) {
                g.drawString(line.toString(), panelX + 22, lineY);
                line.setLength(0);
                line.append(word);
                lineY += 24;
            } else {
                if (line.length() > 0) {
                    line.append(' ');
                }
                line.append(word);
            }
        }
        if (line.length() > 0 && lineY < panelY + panelHeight - 46) {
            g.drawString(line.toString(), panelX + 22, lineY);
        }
    }

    private void drawShapeCluePaper(Graphics2D g, Furniture note,
            int panelX, int panelY, int panelWidth, int panelHeight) {
        java.awt.Image shapeImage = AssetLoader.load(
                "images/puzzle/" + note.getPuzzleShape() + ".png");
        int contentCenterX = panelX + panelWidth / 2;
        int iconSize = Math.min(82, panelWidth / 4);
        int iconY = panelY + 100;
        if (shapeImage != null) {
            g.drawImage(shapeImage, contentCenterX - iconSize / 2, iconY,
                    iconSize, iconSize, null);
        }

        g.setColor(new Color(118, 47, 42));
        g.setFont(GameFont.get(Font.BOLD, 38));
        String equation = "= " + note.getPuzzleNumber();
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(equation, contentCenterX - metrics.stringWidth(equation) / 2,
                iconY + iconSize + 48);
        g.setColor(new Color(110, 82, 61));
        g.setFont(GameFont.get(Font.PLAIN, 15));
        drawCentered(g, "A number is scratched beside the shape.", panelY + panelHeight - 48);
    }

    private void drawShapeGuidePaper(Graphics2D g, Furniture note,
            int panelX, int panelY, int panelWidth) {
        g.setColor(new Color(118, 47, 42));
        g.setFont(GameFont.get(Font.BOLD, 21));
        drawCentered(g, "BACK EXIT SHAPE ORDER", panelY + 73);

        String[] shapes = { "TRIANGLE", "CIRCLE", "SQUARE", "STAR" };
        int rowWidth = Math.min(panelWidth - 36, 320);
        int cellWidth = rowWidth / shapes.length;
        int firstX = panelX + (panelWidth - rowWidth) / 2;
        int iconSize = Math.min(42, cellWidth - 8);
        for (int i = 0; i < shapes.length; i++) {
            java.awt.Image image = AssetLoader.load("images/puzzle/" + shapes[i] + ".png");
            int iconX = firstX + i * cellWidth + (cellWidth - iconSize) / 2;
            if (image != null) {
                g.drawImage(image, iconX, panelY + 104, iconSize, iconSize, null);
            }
            g.setColor(new Color(102, 75, 58));
            g.setFont(GameFont.get(Font.PLAIN, 11));
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(shapes[i], firstX + i * cellWidth
                    + (cellWidth - metrics.stringWidth(shapes[i])) / 2, panelY + 165);
            if (i < shapes.length - 1) {
                g.setColor(new Color(118, 47, 42));
                g.setFont(GameFont.get(Font.BOLD, 20));
                drawCenteredAt(g, ">", firstX + (i + 1) * cellWidth - 6, panelY + 132);
            }
        }
        g.setColor(new Color(110, 82, 61));
        g.setFont(GameFont.get(Font.PLAIN, 14));
        drawCentered(g, "Find the papers to learn each number.", panelY + 202);
    }

    private void drawCenteredAt(Graphics2D g, String text, int centerX, int y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, centerX - metrics.stringWidth(text) / 2, y);
    }

    private void drawWakeFade(Graphics2D g) {
        if (state != PLAYING) {
            return;
        }

        if (openingSequenceStartedAtNanos != 0) {
            long openingElapsed = System.nanoTime() - openingSequenceStartedAtNanos;
            if (openingElapsed < OPENING_FADE_DURATION_NANOS) {
                float openingProgress = Math.max(0f,
                        (float) openingElapsed / OPENING_FADE_DURATION_NANOS);
                int openingAlpha = Math.round(255 * (1f - openingProgress));
                g.setColor(new Color(0, 0, 0, openingAlpha));
                g.fillRect(0, 0, viewportWidth, viewportHeight);
            }
        }

        if (wakeFadeStartedAtNanos == 0) {
            return;
        }

        long elapsed = System.nanoTime() - wakeFadeStartedAtNanos;
        if (elapsed >= WAKE_FADE_DURATION_NANOS) {
            wakeFadeStartedAtNanos = 0;
            return;
        }
        float progress = Math.max(0f, (float) elapsed / WAKE_FADE_DURATION_NANOS);
        int alpha = Math.round(255 * (1f - progress));
        g.setColor(new Color(0, 0, 0, alpha));
        g.fillRect(0, 0, viewportWidth, viewportHeight);
    }

    private void drawPuzzleClues(Graphics2D g) {
        ArrayList<Furniture> discoveredClues = new ArrayList<Furniture>();
        for (String roomKey : House.getRoomKeys()) {
            for (Furniture item : house.getRoom(roomKey).getFurniture()) {
                if (item.isScratchedPaper() && item.isPuzzleDiscovered()) {
                    discoveredClues.add(item);
                }
            }
        }
        if (discoveredClues.isEmpty()) {
            return;
        }

        int iconX = 16;
        int rowHeight = 38;
        int firstRowY = Math.max(96,
                (viewportHeight - discoveredClues.size() * rowHeight) / 2);
        g.setFont(GameFont.get(Font.BOLD, 20));
        g.setColor(Color.WHITE);
        for (int i = 0; i < discoveredClues.size(); i++) {
            Furniture clue = discoveredClues.get(i);
            int rowY = firstRowY + i * rowHeight;
            java.awt.Image shapeImage = AssetLoader.load(
                    "images/puzzle/" + clue.getPuzzleShape() + ".png");
            g.drawImage(shapeImage, iconX, rowY, 32, 32, null);
            g.drawString("= " + clue.getPuzzleNumber(), iconX + 40, rowY + 23);
        }
    }

    // A small "E" key icon that floats above the player's head
    // whenever there is furniture close enough to interact with.
    private void drawInteractPrompt(Graphics2D g) {
        if (openingSequenceActive || playerHidden || !player.getMessage().equals("")) {
            return; // hide it while a message is on screen
        }
        if (player.findNearestFurniture() == null && player.findNearestKey() == null
                && findNearestPuzzleNote() == null && !isNearLockedDoor()
                && !isNearCaretaker()) {
            return; // nothing close enough
        }

        int size = 22;
        int bob = (int) (Math.sin(System.currentTimeMillis() / 180.0) * 3); // floats up and down
        int headTop = player.getY() + player.getHeight()
                - GameObject.CHARACTER_SIZE * 15 / 16;
        int x = player.getX() + player.getWidth() / 2 - size / 2;
        int y = headTop - size - 2 + bob;

        g.setColor(new Color(10, 10, 30, 235));
        g.fillRect(x, y, size, size);
        g.setColor(new Color(250, 226, 132)); // gold border
        g.drawRect(x, y, size, size);
        g.setFont(GameFont.get(Font.BOLD, 18));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString("E", x + (size - fm.stringWidth("E")) / 2, y + 16);
    }

    // Lights out: the whole screen goes almost completely black.
    private void drawBlackout(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 220));
        g.fillRect(0, 0, viewportWidth, viewportHeight);
    }

    private void drawCaretakerWarning(Graphics2D graphics) {
        if (playerHidden || playerCaught || caretaker == null
                || !caretakerRoomKey.equals(currentKey)) {
            return;
        }
        float intensity = caretaker.getWarningIntensity(player);
        if (intensity <= 0f) {
            return;
        }

        float radius = (float) Math.hypot(viewportWidth / 2.0, viewportHeight / 2.0);
        float[] fractions = { 0f, 0.65f, 1f };
        Color[] colors = {
            new Color(90, 0, 0, 0),
            new Color(90, 0, 0, 0),
            new Color(90, 0, 0, 175)
        };
        Graphics2D warning = (Graphics2D) graphics.create();
        warning.setComposite(AlphaComposite.SrcOver.derive(0.4f * intensity));
        warning.setPaint(new RadialGradientPaint(new Point2D.Float(
                viewportWidth / 2f, viewportHeight / 2f), radius, fractions, colors));
        warning.fillRect(0, 0, viewportWidth, viewportHeight);
        warning.dispose();
    }

    // Keep the player's flashlight beam and add the Caretaker's warm lantern pool.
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

        boolean flashlightOn = player.hasFlashlight() && player.isFlashlightOn();
        boolean caretakerPresent = caretaker != null && caretakerRoomKey != null
            && caretakerRoomKey.equals(currentKey);

        Graphics2D overlay = darknessOverlay.createGraphics();
        overlay.setComposite(AlphaComposite.Src);
        overlay.setColor(new Color(0, 0, 0, 220));
        overlay.fillRect(0, 0, width, height);
        overlay.setComposite(AlphaComposite.DstOut);

        if (flashlightOn) {
            Point2D playerCenter = new Point2D.Float(
                offsetX + player.getX() + player.getWidth() / 2,
                offsetY + player.getY() + player.getHeight()
                    - GameObject.CHARACTER_SIZE * 15 / 16
                    + GameObject.CHARACTER_SIZE / 2);
            float beamRadius = 160f;
            float beamAngle = player.getFacing() == Player.UP ? 90f
                : player.getFacing() == Player.DOWN ? 270f
                    : player.getFacing() == Player.LEFT ? 180f : 0f;
            Shape beam = new Arc2D.Float((float) playerCenter.getX() - beamRadius,
                (float) playerCenter.getY() - beamRadius, beamRadius * 2, beamRadius * 2,
                beamAngle - 35f, 70f, Arc2D.PIE);

            float[] characterFractions = { 0f, 0.65f, 1f };
            Color[] characterColors = {
                new Color(0, 0, 0, 230), new Color(0, 0, 0, 180),
                new Color(0, 0, 0, 0)
            };
            overlay.setPaint(new RadialGradientPaint(playerCenter, 42f,
                characterFractions, characterColors));
            overlay.fillRect(0, 0, width, height);

            overlay.setClip(beam);
            float[] beamFractions = { 0f, 0.7f, 1f };
            Color[] beamColors = {
                new Color(0, 0, 0, 255), new Color(0, 0, 0, 150),
                new Color(0, 0, 0, 0)
            };
            overlay.setPaint(new RadialGradientPaint(playerCenter, beamRadius,
                beamFractions, beamColors));
            overlay.fillRect(0, 0, width, height);
            overlay.setClip(null);
        }

        Point2D caretakerCenter = null;
        float caretakerRadius = 68f;
        float[] caretakerFractions = { 0f, 0.35f, 0.72f, 1f };
        Color[] caretakerMask = {
            new Color(0, 0, 0, 250), new Color(0, 0, 0, 225),
            new Color(0, 0, 0, 145), new Color(0, 0, 0, 0)
        };
        if (caretakerPresent) {
            int caretakerSpriteHeight = GameObject.CHARACTER_SIZE * 3 / 2;
            caretakerCenter = new Point2D.Float(
                offsetX + caretaker.getX() + caretaker.getWidth() / 2f,
                offsetY + caretaker.getY() + caretaker.getHeight()
                    - caretakerSpriteHeight * 15 / 16
                    + caretakerSpriteHeight / 2f);
            overlay.setPaint(new RadialGradientPaint(caretakerCenter, caretakerRadius,
                caretakerFractions, caretakerMask));
            overlay.fillRect(0, 0, width, height);
        }
        overlay.dispose();

        g.drawImage(darknessOverlay, 0, 0, null);

        if (caretakerPresent) {
            Graphics2D glow = (Graphics2D) g.create();
            Color[] warmGlow = {
                new Color(255, 190, 92, 48), new Color(255, 181, 78, 35),
                new Color(255, 170, 64, 13), new Color(255, 170, 64, 0)
            };
            glow.setPaint(new RadialGradientPaint(caretakerCenter, caretakerRadius,
                caretakerFractions, warmGlow));
            glow.fillRect(0, 0, width, height);
            glow.dispose();
        }
    }

    // HUD layout from the concept art.
    private void drawHud(Graphics2D g) {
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
        int heartsX = viewportWidth - 87;
        for (int i = 0; i < 3; i++) {
            drawHeart(g, heartsX + i * 28, 24, i < player.getHealth());
        }

        ArrayList<Player.InventoryItem> inventory = player.getInventoryItems();
        g.setFont(GameFont.get(Font.PLAIN, 12));
        for (int i = 0; i < Player.INVENTORY_CAPACITY; i++) {
            int slotX = 72 + i * 42;
            int slotY = 18;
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
            } else if (item != null && item.isFuse()) {
                java.awt.Image fuseImage = AssetLoader.load("images/items/fuse.png");
                g.drawImage(fuseImage, slotX + 7, slotY + 7, 16, 16, null);
            }
            g.setColor(new Color(255, 255, 255, 190));
            g.drawString(Integer.toString(i + 1), slotX + 11, 60);
        }

        g.setColor(new Color(255, 255, 255, 190));
        g.drawString("ITEMS (1-4)", 72, 74);
        Player.InventoryItem selectedItem = player.getSelectedInventoryItem();
        String selectionLabel = selectedItem == null ? "Selected: Empty"
                : "Selected: " + selectedItem.getDisplayName();
        g.drawString(selectionLabel, 72, 88);

        int staminaY = viewportHeight - 30;
        g.setColor(new Color(255, 255, 255, 190));
        g.drawString("STAMINA", 18, staminaY + 10);
        double staminaRatio = player.getStamina() / Player.MAX_STAMINA;
        g.setColor(new Color(30, 32, 66));
        g.fillRect(64, staminaY, 146, 10);
        if (staminaRatio > 0) {
            g.setColor(staminaRatio <= 0.25 ? new Color(220, 72, 76)
                    : staminaRatio <= 0.5 ? new Color(238, 190, 70)
                            : new Color(80, 196, 128));
            g.fillRect(65, staminaY + 1, (int) (144 * staminaRatio), 8);
        }
        g.setColor(new Color(100, 100, 170));
        g.drawRect(64, staminaY, 146, 10);

        g.setColor(new Color(255, 255, 255, 170));
        g.setFont(GameFont.get(Font.PLAIN, 14));
        String controls = "WASD move   SHIFT run   1-4 select   E use   G drop   F light";
        int controlsWidth = g.getFontMetrics().stringWidth(controls);
        g.drawString(controls, viewportWidth - controlsWidth - 10, viewportHeight - 12);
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
        g.setColor(Color.WHITE);
        g.setFont(GameFont.get(Font.BOLD, 18));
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
        g.setFont(GameFont.get(Font.BOLD, 24));
        drawCentered(g, room.getName(), 183);
    }

    private void drawFinished(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 215));
        g.fillRect(0, 0, viewportWidth, viewportHeight);
        g.setColor(Color.WHITE);
        g.setFont(GameFont.get(Font.BOLD, 32));
        if (gameLost) {
            drawCentered(g, "GAME OVER", viewportHeight / 2 - 10);
            g.setFont(GameFont.get(Font.PLAIN, 18));
            drawCentered(g, "The caretaker caught you.", viewportHeight / 2 + 24);
        } else {
            drawCentered(g, "You escaped through the " + escapedName + "!", viewportHeight / 2 - 10);
            g.setFont(GameFont.get(Font.PLAIN, 18));
            drawCentered(g, "You found your way out.", viewportHeight / 2 + 24);
        }
        drawCentered(g, "Press E to play again.", viewportHeight / 2 + 54);
    }

    private void drawCaught(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 215));
        g.fillRect(0, 0, viewportWidth, viewportHeight);
        g.setColor(Color.WHITE);
        g.setFont(GameFont.get(Font.BOLD, 26));
        drawCentered(g, "The caretaker caught you.", viewportHeight / 2 - 8);
        g.setFont(GameFont.get(Font.PLAIN, 18));
        drawCentered(g, "Respawning...", viewportHeight / 2 + 24);
    }

    // Helper: writes text in the horizontal middle of the panel.
    private void drawCentered(Graphics2D g, String text, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (viewportWidth - fm.stringWidth(text)) / 2, y);
    }
}
