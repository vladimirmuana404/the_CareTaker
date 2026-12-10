THE CARETAKER: NO ROOM TO ESCAPE  (Version 3: the whole house, one room at a time)
==================================================================================
FOLDERS
  src/      all .java files
  assets/   your images and sounds (see assets/README.txt)
  lib/      JLayer MP3 playback library and license
  assets/sounds/bgm1.mp3 plays in the menu, bgm2.mp3 during gameplay, and
  bgm3.mp3 when the caretaker is close or chasing the player. cursor_bgm.wav
  plays when the cursor enters a menu button.
  Optional noise effects are key_drop.wav, running_footstep.wav, and
  door_unlock.wav in assets/sounds. All three are WAV one-shot sounds.

RUN (open this folder and run):
    run.bat
  This recompiles all Java sources into bin before each launch and uses bin
  and the JLayer MP3 library explicitly, avoiding stale .class files in src
  or an IDE output folder.
  The working directory is set to this folder so assets and saves are found.
  To compile without launching the game, run: run.bat --build-only
  In VS Code, choose the "CareTaker: Launch" debug configuration; it builds
  first and includes the MP3 library on the runtime classpath.
  The game opens in a centered window; press Alt+F4 to close it.
  Choose NEW GAME to select a character, or LOAD GAME to resume the autosave.
  Progress is saved every two seconds, when returning to the menu, and when closing.
  The save file is created as savegame.properties in this folder.

CONTROLS
  Mouse = hover/click menu buttons   W/S or UP/DOWN = menu selection
  ENTER = select   ESC = back
  A new game starts with a wake-up dialogue; press E, ENTER, SPACE, or click to advance.
  Edit its lines in the OPENING_DIALOGUE array near the top of src/GamePanel.java.
  WASD / Arrows = move   SHIFT = run (uses stamina and makes audible footsteps)
  1-4 = select an inventory slot   E = interact / use the selected key
  G = drop the selected inventory item; press E nearby to pick it up again
  (keys must be touched first)
  H = hide under beds or near other hiding spots; move, press H again, or press E to come out
  F = toggle the flashlight when you have picked it up
  Sound effects play when sprinting, opening an unlocked door, searching furniture,
  and when the caretaker notices, loses, or investigates the player.
  The four inventory slots are shared by keys, fuses, the flashlight, and the
  baseball bat. Hidden keys
  appear beside furniture; touch one and press E to pick it up. Use the matching
  selected key near a locked door and press E. Full inventory leaves pickups
  where they are.   Find the three fuses and their clue papers in the Electrical Room, Kitchen,
  and Caretaker's Bedroom. Select each fuse and press E at the generator in the
  Electrical Room to install it; when all three are installed, press E again to
  start the generator and unlock the Garage Exit.
  The baseball bat is in the starting bedroom; select it and
  press E anytime to swing, stunning the caretaker for 15 seconds if she is
  nearby. The caretaker detects the player within four tiles when it has line
  of sight, investigates nearby players blocked by obstacles, and can also
  react to running footsteps or a door unlock in the same room.
  The key-drop noise event is ready for a key-drop action; keys do not currently
  drop in the game. Using a matching key shows it pointing in the direction the
  player is facing.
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
  Doors start locked and block the doorway. Find the key for a specific door by standing near its
  hiding place and pressing E. The equipped key unlocks its door when you get
  close; unlocked doorways stay unlocked from both rooms. Green arrows with a
  name tag are exits.

FILES
  House.java   builds all 10 rooms (furniture and doors). Edit this to change the house.
  Room.java    one room (its map, furniture and doors)
  Door.java    a door to the next room, or an exit to the outside
  GamePanel.java  game loop, drawing, HUD, switching rooms
