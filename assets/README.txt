ASSETS - 16-BIT STYLE (HOW THEY ARE LINKED)
===========================================
Every picture is drawn SMALL and the game scales it up 3x with sharp pixels.
So a tile is 16x16 here and shows as 48x48 on screen. Draw at these native sizes.

Every picture is loaded by AssetLoader.java using a path INSIDE this folder.
Missing file = the game draws a colored placeholder, so you can replace images
one at a time. To swap art: save a PNG with the SAME NAME and run again.
Use PNG with a transparent background. Do not anti-alias or blur: crisp pixels!

fonts/VT323-Regular.ttf is the locally loaded VT323 button-label font.
Its SIL Open Font License is included as fonts/OFL.txt.

FILE (inside assets/)                 NATIVE SIZE   NOTES
images/player/male/                   male character and directional walk frames
images/player/female/                 female character and directional walk frames
images/player/<gender>/player_down.png  facing down (front)
images/player/<gender>/player_up.png    facing up (back)
images/player/<gender>/player_left.png  facing left
images/player/<gender>/player_right.png facing right
images/player/<gender>/Back_1.png - Back_4.png  walking away
images/player/<gender>/Front_2.png - Front_3.png walking toward the screen
images/player/<gender>/Left_1.png - Left_4.png  walking left
images/player/<gender>/Right_1.png - Right_4.png walking right
The female front-facing sprite is in images/player/female/player_down.png.
The female down-walk uses this sprite; other directions currently use copies of
the available shared frames until matching female directional art is added.
images/caretaker.png                  16x16         legacy static caretaker sprite
images/caretaker/idle.png             64x96         animated caretaker idle pose
images/caretaker/walking/<direction>_01.png - _08.png  directional walk cycles
images/caretaker/running/<direction>_01.png - _08.png  directional chase cycles
images/caretaker/searching/search_01.png - _08.png     searching animation
Caretaker frames scale to 48x72 on screen; the collision hitbox remains 28x24.
images/items/flashlight.png           16x16         starting-room flashlight pickup and inventory icon
images/puzzle/<SHAPE>.png             16x16         transparent shape clue icons
sounds/bgm1.mp3                       main-menu background music
sounds/bgm2.mp3                       gameplay background music
sounds/bgm3.mp3                       caretaker chase background music
sounds/cursor_bgm.wav                 menu button hover sound effect

images/tiles/floor_wood.png           16x16         bedrooms, living room, hallway, dining room
images/tiles/floor_tile.png           16x16         kitchen
images/tiles/floor_bathroom.png       16x16         bathroom
images/tiles/floor_stone.png          16x16         storage, electrical room, garage
images/tiles/wall_house.png           16x16         walls of every room
images/tiles/floor_grass.png          16x16         (not used right now)
images/tiles/wall_hedge.png           16x16         (not used right now)

images/doors/door_ns.png              16x16         door in a top or bottom wall
images/doors/door_ew.png              16x16         door in a left or right wall
images/exits/exit_north.png           16x16         green arrow up    (Back Exit)
images/exits/exit_south.png           16x16         green arrow down  (Front Exit)
images/exits/exit_east.png            16x16         green arrow right (Garage Exit)
images/exits/exit_west.png            16x16         green arrow left  (not used right now)

images/furniture/bed.png              32x48         (2x3 tiles)  blue bed
images/furniture/bed_purple.png       32x48         (2x3)        master bedroom
images/furniture/wardrobe.png         32x16         (2x1)
images/furniture/desk.png             32x16
images/furniture/bookshelf.png        32x16
images/furniture/shelf_metal.png      32x16
images/furniture/sofa.png             32x16
images/furniture/counter.png          32x16
images/furniture/tv_stand.png         32x16
images/furniture/electrical_panel.png 32x16
images/furniture/table.png            32x32         (2x2)
images/furniture/car.png              32x48         (2x3)
images/furniture/bathtub.png          16x32         (1x2)
images/furniture/rug.png              48x32         (3x2)
images/furniture/rug_long.png         80x32         (5x2)
images/furniture/fridge.png           16x16         (1x1)
images/furniture/plant.png            16x16
images/furniture/crate.png            16x16
images/furniture/nightstand.png       16x16
images/furniture/toilet.png           16x16
images/furniture/sink.png             16x16
CHARACTERS: the player and the Caretaker are drawn 16x16 and shown 56x56 on screen
(change CHARACTER_SIZE in GameObject.java to make them bigger or smaller).
Their hitbox is only the feet area (28x24). See setCharacterSprite() in GameObject.java.

ADD NEW FURNITURE:
  1. Save the picture in images/furniture/ (example: lamp.png, 16x16 pixels)
  2. In House.java add one line inside the room you want:
       r.addSolid("lamp.png", 4, 6, 1, 1, "A flickering lamp.");
     (file, column, row, width in tiles, height in tiles, text when pressing E)
  The picture must be (width in tiles x 16) by (height in tiles x 16) pixels.
