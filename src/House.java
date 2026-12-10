import java.awt.Color;
import java.util.HashSet;
import java.util.HashMap;

// The whole house, based on your floor plan.
//
// DATA STRUCTURE: this is a GRAPH. Every room is a node, every door is a link
// to another room (a door stores the key of the room it leads to).
//
//   TOP     Master Bedroom  <->  Living Room  <->  Bedroom 2        (Back Exit is on top of the Living Room)
//   MIDDLE  Bathroom        <->  Hallway      <->  Kitchen          (Garage Exit is on the right of the Kitchen)
//   BOTTOM  Storage <-> Electrical Room <-> Hallway <-> Dining Room <-> Garage   (Front Exit is below the Hallway)
//
// The Living Room connects down to the Hallway.
public class House {

    public static final String START_ROOM = "bedroom1";
    public static final String CARETAKER_HOME_ROOM = "bedroom2";
    public static final String CARETAKER_HOME_DOOR_ID = "living_bedroom2";
    public static final String PUZZLE_EXIT_DOOR_ID = "living_back_exit";
    public static final String PUZZLE_EXIT_CODE = "4729";
    public static final String FRONT_EXIT_DOOR_ID = "hallway_front_exit";
    public static final String KITCHEN_GARAGE_EXIT_DOOR_ID = "kitchen_garage_exit";
    public static final String FRONT_EXIT_CODE = "1246";
    public static final int PUZZLE_PAPER_COUNT = 4;
    private static final String[] ROOM_KEYS = {
            "bedroom1", "living", "bedroom2", "bathroom", "hallway",
            "kitchen", "storage", "electrical", "dining", "garage"
    };

    private static final Color WOOD = new Color(92, 62, 42);
    private static final Color TILE = new Color(160, 144, 124);
    private static final Color STONE = new Color(84, 82, 88);
    private static final Color BATH = new Color(158, 194, 214);
    private static final Color WALL = new Color(54, 50, 68);

    // DATA STRUCTURE: HashMap (room key -> Room).
    // A room is built the first time you enter it, then kept (so it stays the same).
    private HashMap<String, Room> rooms = new HashMap<String, Room>();
    private HashSet<String> unlockedDoors = new HashSet<String>();

    public static String[] getRoomKeys() {
        return ROOM_KEYS.clone();
    }

    public static boolean isKnownRoom(String key) {
        for (String roomKey : ROOM_KEYS) {
            if (roomKey.equals(key)) {
                return true;
            }
        }
        return false;
    }

    public Room getRoom(String key) {
        if (!rooms.containsKey(key)) {
            Room room = createRoom(key);
            rooms.put(key, room);
            for (Door door : room.getDoors()) {
                if (unlockedDoors.contains(door.getDoorId())) {
                    door.unlock();
                }
            }
        }
        return rooms.get(key);
    }

    public void unlockDoor(String doorId) {
        unlockedDoors.add(doorId);
        for (Room room : rooms.values()) {
            room.unlockDoor(doorId);
        }
    }

    // Makes an empty room (walls around, floor inside) of the given size in tiles.
    private Room newRoom(String key, String name, int cols, int rows, String floorFile, Color floorColor) {
        TileMap map = new TileMap(cols, rows, floorFile, "wall_house.png", floorColor, WALL);
        return new Room(key, name, map);
    }

    // Positions are in TILES: (column, row), counted from the top-left corner of the room.
    private Room createRoom(String key) {
        Room r;

        if (key.equals("bedroom1")) {
            r = newRoom(key, "Master Bedroom", 12, 9, "floor_wood.png", WOOD);
            r.setStart(3, 2);
            r.addDoor(11, 4, Door.EAST, "living", "bedroom1_living");
            r.addDecor("rug.png", 3, 3, 3, 2);
            r.addFlashlight(4, 1);
            r.addBaseballBat(4, 2);
            r.addHideable("bed_purple.png", 1, 1, 2, 3, "A neatly made bed with purple sheets.");
            r.addSolid("nightstand.png", 3, 1, 1, 1, "A nightstand with a warm lamp.");
            r.addKeyHiddenIn("wardrobe.png", 7, 1, 2, 1, "An old wardrobe.",
                    "bedroom1_living", "the wardrobe", true);
            r.addSolid("plant.png", 10, 7, 1, 1, "A dying plant.");
            r.addShapeGuide(8, 7);
            r.addCluePaper(5, 4,
                    "Where clothes sleep, a small metal tooth waits.");

        } else if (key.equals("living")) {
            r = newRoom(key, "Living Room", 16, 11, "floor_wood.png", WOOD);
            r.setStart(7, 5);
            r.addExit(7, 0, Door.NORTH, "Back Exit", "living_back_exit");
            r.addDoor(7, 10, Door.SOUTH, "hallway", "living_hallway");
            r.addDoor(0, 5, Door.WEST, "bedroom1", "bedroom1_living");
            r.addDoor(15, 5, Door.EAST, "bedroom2", "living_bedroom2");
            r.addDecor("rug.png", 5, 4, 3, 2);
            r.addKeyHiddenIn("sofa.png", 5, 7, 2, 1, "A worn-out sofa.",
                    "living_bedroom2", "the worn-out sofa", true);
            r.addKeyHiddenIn("sofa.png", 8, 7, 2, 1,
                    "Another sofa. The cushions are torn.", "living_hallway",
                    "the torn sofa", true);
            r.addSolid("tv_stand.png", 9, 1, 2, 1,
                    "A TV that only shows static.");
            r.addSolid("bookshelf.png", 12, 1, 2, 1, "Books about the house's history.");
            r.addTabletopClock(12, 1);
            r.addSolid("plant.png", 5, 1, 1, 1, "A dried-out plant.");
            r.addSolid("plant.png", 14, 8, 1, 1, "A plant that is somehow still alive.");
            r.addSolid("plant.png", 1, 8, 1, 1, "A wilted plant.");

        } else if (key.equals("bedroom2")) {
            r = newRoom(key, "Bedroom 2", 12, 9, "floor_wood.png", WOOD);
            r.setStart(2, 4);
            r.setCaretaker(9, 5);
            r.addDoor(0, 4, Door.WEST, "living", "living_bedroom2");
            r.addDecor("rug.png", 4, 5, 3, 2);
            r.addSolid("desk.png", 1, 1, 2, 1, "A desk with scratched initials.");
            r.addSolid("bookshelf.png", 4, 1, 2, 1, "Dusty old books.");
            r.addHideable("bed.png", 8, 1, 2, 3, "A bed with blue sheets.");
            r.addSolid("nightstand.png", 10, 1, 1, 1, "A nightstand with a lamp.");
            r.addHiddenFuse("plant.png", 10, 7, 1, 1,
                    "A potted plant. Something is hidden inside.", 3);
            r.addScratchedPaper(5, 6, "TRIANGLE", 4);
            r.addCluePaper(7, 7,
                    "A green watcher near the resting place keeps something bright.");

        } else if (key.equals("bathroom")) {
            r = newRoom(key, "Bathroom", 10, 8, "floor_bathroom.png", BATH);
            r.setStart(7, 4);
            r.addDoor(9, 4, Door.EAST, "hallway", "hallway_bathroom");
            r.addSolid("bathtub.png", 1, 1, 1, 2, "A bathtub. The water is still.");
            r.addSolid("toilet.png", 3, 1, 1, 1, "A toilet.");
            r.addSolid("sink.png", 5, 1, 1, 1, "A sink with a cracked mirror.");
            r.addSolid("plant.png", 8, 6, 1, 1, "A small plant.");
            r.addScratchedPaper(6, 6, "CIRCLE", 7);

        } else if (key.equals("hallway")) {
            r = newRoom(key, "Hallway", 16, 12, "floor_wood.png", WOOD);
            r.setStart(7, 5);
            r.addDoor(7, 0, Door.NORTH, "living", "living_hallway");
            r.addDoor(0, 3, Door.WEST, "bathroom", "hallway_bathroom");
            r.addDoor(15, 3, Door.EAST, "kitchen", "hallway_kitchen");
            r.addDoor(0, 8, Door.WEST, "electrical", "hallway_electrical");
            r.addDoor(15, 8, Door.EAST, "dining", "hallway_dining");
            r.addExit(7, 11, Door.SOUTH, "Front Exit", "hallway_front_exit");
            r.addDecor("rug_long.png", 5, 5, 5, 2);
            r.addKeyHiddenIn("bookshelf.png", 9, 1, 2, 1,
                    "A shelf of faded photographs.", "hallway_dining",
                    "the bookshelf", false);
            r.addKeyHiddenIn("plant.png", 13, 1, 1, 1,
                    "A tall plant.", "hallway_kitchen", "the tall plant", false);
            r.addKeyHiddenIn("plant.png", 2, 10, 1, 1,
                    "A plant in the corner.", "hallway_electrical",
                    "the corner plant", false);
            r.addKeyHiddenIn("wardrobe.png", 10, 10, 2, 1, "A coat closet.",
                    "hallway_bathroom", "the coat closet", true);
            r.addKeyHiddenIn("box.png", 4, 9, 1, 1,
                    "A storage box tucked against the wall.", "hallway_front_exit",
                    "the storage box", false);

        } else if (key.equals("kitchen")) {
            r = newRoom(key, "Kitchen", 12, 9, "floor_tile.png", TILE);
            r.setStart(2, 4);
            r.addDoor(0, 4, Door.WEST, "hallway", "hallway_kitchen");
            r.addExit(11, 4, Door.EAST, "Garage Exit", KITCHEN_GARAGE_EXIT_DOOR_ID);
            r.addSolid("counter.png", 3, 1, 2, 1, "A kitchen counter.");
            r.addSolid("counter.png", 5, 1, 2, 1, "Dirty dishes are piled up.");
            r.addSolid("counter.png", 7, 1, 2, 1, "A counter with an old sink.");
            r.addKeyHiddenIn("fridge.png", 9, 1, 1, 1, "The fridge hums. Better not open it.",
                    KITCHEN_GARAGE_EXIT_DOOR_ID, "the fridge", false);
            r.addSolid("table.png", 4, 4, 2, 2, "A heavy kitchen table.");
            r.addSolid("plant.png", 10, 7, 1, 1, "A wilted herb pot.");
            r.addScratchedPaper(2, 7, "SQUARE", 2);
            r.addCluePaper(8, 2,
                    "The cold box keeps its secrets close; look where the counter ends.");
            r.addHiddenFuse("container.png", 1, 1, 1, 1,
                    "A container with a fuse inside.", 2);

        } else if (key.equals("storage")) {
            r = newRoom(key, "Storage Room", 12, 9, "floor_stone.png", STONE);
            r.setStart(9, 4);
            r.setCaretaker(6, 3);
            r.addDoor(11, 4, Door.EAST, "electrical", "storage_electrical");
            r.addSolid("shelf_metal.png", 3, 1, 2, 1, "Metal shelves full of boxes.");
            r.addSolid("shelf_metal.png", 6, 1, 2, 1, "Boxes of rusty tools.");
            r.addSolid("shelf_metal.png", 9, 1, 2, 1, "Jars and cables.");
            r.addHideable("box.png", 2, 5, 1, 1, "A big box.");
            r.addHideable("box.png", 3, 5, 1, 1, "Another big box.");
            r.addSolid("box.png", 9, 6, 1, 1, "A sealed box.");
            r.addSolid("desk.png", 5, 6, 2, 1, "A workbench with scattered parts.");

        } else if (key.equals("electrical")) {
            r = newRoom(key, "Electrical Room", 10, 8, "floor_stone.png", STONE);
            r.setStart(7, 4);
            r.addDoor(0, 4, Door.WEST, "storage", "storage_electrical");
            r.addDoor(9, 4, Door.EAST, "hallway", "hallway_electrical");
            r.addSolid("shelf_metal.png", 1, 1, 2, 1, "Shelves of spare parts.");
            r.addGenerator(4, 1);
            r.addKeyHiddenIn("box.png", 8, 1, 1, 1, "A box of old wires.",
                    "storage_electrical", "the box of old wires", false);
            r.addSolid("box.png", 4, 6, 1, 1, "A heavy box.");
            r.addHiddenFuse("box.png", 6, 1, 1, 1,
                    "A heavy box. Something is hidden inside.", 1);
            r.addCluePaper(6, 3,
                    "Beside the silent machine, a plain box holds a spark.");

        } else if (key.equals("dining")) {
            r = newRoom(key, "Dining Room", 12, 9, "floor_wood.png", WOOD);
            r.setStart(2, 4);
            r.addDoor(0, 4, Door.WEST, "hallway", "hallway_dining");
            r.addDoor(11, 4, Door.EAST, "garage", "dining_garage");
            r.addHideable("table.png", 4, 3, 2, 2, "A dining table set for guests who never came.");
            r.addKeyHiddenIn("plant.png", 1, 7, 1, 1, "A potted plant.",
                    "dining_garage", "the potted plant", false);
            r.addSolid("nightstand.png", 1, 3, 1, 1, "A side table with a lamp.");
            r.addSolid("bookshelf.png", 9, 1, 2, 1, "A china cabinet.");
            r.addScratchedPaper(6, 7, "STAR", 9);

        } else {
            // garage
            r = newRoom("garage", "Garage", 14, 9, "floor_stone.png", STONE);
            r.setStart(2, 4);
            r.addDoor(0, 4, Door.WEST, "dining", "dining_garage");
            r.addSolid("car.png", 7, 2, 2, 3, "A car. The doors are locked and the tank is empty.");
            r.addHideable("box.png", 3, 6, 1, 1, "A box of old tires.");
            r.addSolid("box.png", 4, 6, 1, 1, "A box of oily rags.");
            r.addSolid("shelf_metal.png", 10, 1, 2, 1, "Cans of paint and oil.");
            r.addSolid("box.png", 1, 6, 1, 1, "A dusty box.");
        }
        return r;
    }
}
