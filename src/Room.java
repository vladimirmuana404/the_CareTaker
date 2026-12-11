import java.util.ArrayList;

// One room of the house. Only ONE room is on screen at a time (the full room,
// centered in the window). Doors lead to the next room.
public class Room {

    // The window always fits 16 x 12 tiles. Smaller rooms are centered inside it.
    public static final int SCREEN_COLS = 16;
    public static final int SCREEN_ROWS = 12;

    private String key;     // short id the doors use, e.g. "bedroom1"
    private String name;    // shown on screen, e.g. "Master Bedroom"
    private TileMap map;

    // DATA STRUCTURE: ArrayLists of everything inside this room.
    private ArrayList<Furniture> furniture = new ArrayList<Furniture>();
    private ArrayList<Door> doors = new ArrayList<Door>();

    private int startCol = 1;
    private int startRow = 1;
    private int caretakerCol = -1;   // -1 means "no Caretaker in this room"
    private int caretakerRow = -1;

    public Room(String key, String name, TileMap map) {
        this.key = key;
        this.name = name;
        this.map = map;
    }

    // ---- getters (encapsulation) ----
    public String getKey() { return key; }
    public String getName() { return name; }
    public TileMap getMap() { return map; }
    public ArrayList<Furniture> getFurniture() { return furniture; }
    public ArrayList<Door> getDoors() { return doors; }
    public int getStartCol() { return startCol; }
    public int getStartRow() { return startRow; }
    public int getCaretakerCol() { return caretakerCol; }
    public int getCaretakerRow() { return caretakerRow; }
    public boolean hasCaretaker() { return caretakerCol >= 0; }

    // How far the room is moved from the top-left of the window so it sits in the middle.
    public int getOffsetX() { return (SCREEN_COLS - map.getCols()) * TileMap.TILE_SIZE / 2; }
    public int getOffsetY() { return (SCREEN_ROWS - map.getRows()) * TileMap.TILE_SIZE / 2; }

    // ---- small helper methods used by House.java to build rooms ----
    public void setStart(int col, int row) { startCol = col; startRow = row; }
    public void setCaretaker(int col, int row) { caretakerCol = col; caretakerRow = row; }

    public void addSolid(String file, int col, int row, int w, int h, String text) {
        furniture.add(new Furniture(file, col, row, w, h, true, false, text));
    }
    public void addTabletopClock(int col, int row) {
        furniture.add(new Furniture("tabletop_clock.png", col, row, 1, 1,
                false, false, "This clock is broken. Its hands are stuck at 12:46."));
    }
    public void addHideable(String file, int col, int row, int w, int h, String text) {
        furniture.add(new Furniture(file, col, row, w, h, true, true, text));
    }
    public void addKeyHiddenIn(String file, int col, int row, int w, int h, String text,
                               String doorId, String locationHint, boolean hideable) {
        addKeyHiddenIn(file, col, row, w, h, text, doorId, locationHint, hideable, false);
    }
    public void addKeyHiddenIn(String file, int col, int row, int w, int h, String text,
                               String doorId, String locationHint, boolean hideable,
                               boolean keyOnLeft) {
        addKeyHiddenIn(file, col, row, w, h, text, doorId, locationHint,
                hideable, keyOnLeft, false);
    }

    public void addKeyHiddenIn(String file, int col, int row, int w, int h, String text,
                               String doorId, String locationHint, boolean hideable,
                               boolean keyOnLeft, boolean keyBelow) {
        String keyHint = "Something small is tucked near " + locationHint + ".";
        furniture.add(new Furniture(file, col, row, w, h, true, hideable,
                text, doorId, keyHint, false, false, keyOnLeft, keyBelow));
    }

    public void addFlashlight(int col, int row) {
        furniture.add(new Furniture("flashlight.png", col, row, 1, 1, true,
                false, "A flashlight. Press F to switch it on or off.", null, null, true));
    }

    public void addBaseballBat(int col, int row) {
        furniture.add(new Furniture("baseball_bat.png", col, row, 1, 1, true,
                false, "A baseball bat.", null, null, false, true));
    }

    public void addFuse(int col, int row, int fuseNumber) {
        furniture.add(new Furniture(col, row, fuseNumber));
    }

    public void addHiddenFuse(String file, int col, int row, int w, int h,
                              String text, int fuseNumber) {
        furniture.add(new Furniture(file, col, row, w, h, text, fuseNumber));
    }

    public void addCluePaper(int col, int row, String text) {
        furniture.add(new Furniture(col, row, text));
    }

    public void addGenerator(int col, int row) {
        Furniture generator = new Furniture("electrical_panel.png", col, row, 2, 1,
                true, false, "The generator control panel. It has three fuse slots.");
        generator.setGenerator();
        furniture.add(generator);
    }

    public Furniture addDroppedItem(int x, int y, String itemType, String doorId) {
        return addDroppedItem(x, y, itemType, doorId, 0);
    }

    public Furniture addDroppedItem(int x, int y, String itemType, String doorId,
                                    int fuseNumber) {
        Furniture item = new Furniture(x, y, itemType, doorId, fuseNumber);
        furniture.add(item);
        return item;
    }

    public void addDroppedItem(Furniture item) {
        if (item == null || !item.isDroppedItem()) {
            throw new IllegalArgumentException("Only dropped items can be added to a room.");
        }
        furniture.add(item);
    }

    public ArrayList<Furniture> getDroppedItems() {
        ArrayList<Furniture> items = new ArrayList<Furniture>();
        for (Furniture item : furniture) {
            if (item.isDroppedItem()) {
                items.add(item);
            }
        }
        return items;
    }

    public void addShapeGuide(int col, int row) {
        furniture.add(new Furniture(col, row, null, 0, true));
    }

    public void addScratchedPaper(int col, int row, String shape, int number) {
        furniture.add(new Furniture(col, row, shape, number, false));
    }

    public ArrayList<String> getUnfoundKeyHints() {
        ArrayList<String> hints = new ArrayList<String>();
        for (Furniture item : furniture) {
            if (item.hasKey()) {
                hints.add(item.getKeyHint());
            }
        }
        return hints;
    }
    public void addDecor(String file, int col, int row, int w, int h) {
        furniture.add(new Furniture(file, col, row, w, h, false, false, ""));   // rugs: walk over them
    }

    public void unlockDoor(String doorId) {
        for (Door door : doors) {
            if (door.getDoorId().equals(doorId)) {
                door.unlock();
            }
        }
    }

    // Reuse a doorId on both sides of one passage so unlocking persists between rooms.
    // A door to another room. Put it in a wall tile (the border of the room).
    public void addDoor(int col, int row, int direction, String targetRoom, String doorId) {
        map.setDoor(col, row);
        Door door = new Door(col, row, direction, targetRoom, null, doorId);
        door.lock();
        doors.add(door);
    }

    // A door that leads OUTSIDE (escape!).
    public void addExit(int col, int row, int direction, String exitName, String doorId) {
        map.setDoor(col, row);
        Door door = new Door(col, row, direction, null, exitName, doorId);
        door.lock();
        doors.add(door);
    }
}
