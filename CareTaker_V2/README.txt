THE CARETAKER: NO ROOM TO ESCAPE  (Version 3: the whole house, one room at a time)
==================================================================================
FOLDERS
  src/      all .java files
  assets/   your images and sounds (see assets/README.txt)

RUN (open a terminal IN THIS FOLDER, not inside src):
    javac -d bin src/*.java
    java -cp bin Main
  (delete the old "bin" folder first if you had an older version)

RUN IN AN IDE: open THIS folder as the project and run Main.java.
  The working directory must be this folder or the assets will not be found
  (the console prints MISSING: ... if that happens).
  The game opens in a centered window; press Alt+F4 to close it.
  Choose NEW GAME to select a character, or LOAD GAME to resume the autosave.
  Progress is saved every two seconds, when returning to the menu, and when closing.
  The save file is created as savegame.properties in this folder.

CONTROLS
  Mouse = hover/click menu buttons   W/S or UP/DOWN = menu selection
  ENTER = select   ESC = back
  WASD / Arrows = move   SHIFT = run (uses stamina; recovers when not running)
  1-4 = select an inventory slot   E = interact / use the selected key
  H = hide near a hiding spot; move, press H again, or press E to come out
  F = toggle the flashlight when you have picked it up
  The four inventory slots are shared by keys and the flashlight. Hidden keys
  appear beside furniture; touch one and press E to pick it up. Use the matching
  selected key near a locked door and press E. Full inventory leaves pickups
  where they are. The baseball bat is in the starting bedroom; select it and
  press E near the caretaker to stun her for 15 seconds.
  The Back Exit keeps its padlock but uses a number puzzle instead of a key:
  read the shape order in the Master Bedroom, then find all four scratched
  papers that map shapes to numbers. Press E at the Back Exit padlock to enter
  the four-digit code. The Front and Garage exits still use their keys.

HOW THE MAP WORKS
  The game shows ONE FULL ROOM at a time. Walk through a door (a gap in the wall)
  and you appear in the next room, right next to the door you came through.

  THE HOUSE (matches your floor plan)

     Master Bedroom  <->  Living Room  <->  Bedroom 2          Back Exit = top of the Living Room
                              |
     Bathroom  <->  Hallway  <->  Kitchen                      Garage Exit = right side of the Kitchen
                    |  |  |
     Storage <-> Electrical Room   Dining Room <-> Garage      Front Exit = bottom of the Hallway

  You start in the Master Bedroom.
  Doors start locked. Find the key for a specific door by standing near its
  hiding place and pressing E. The equipped key unlocks its door when you get
  close; unlocked doorways stay unlocked from both rooms. Green arrows with a
  name tag are exits.

FILES
  House.java   builds all 10 rooms (furniture and doors). Edit this to change the house.
  Room.java    one room (its map, furniture and doors)
  Door.java    a door to the next room, or an exit to the outside
  GamePanel.java  game loop, drawing, HUD, switching rooms
