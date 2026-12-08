# Blockfall: Minecraft Mod Design Notes

Dec 5, 2026 · @Zac

## Concept

Blockfall is a Fabric mod that turns a falling-block puzzle into a giant structure standing upright in the Minecraft world, built from full-size blocks. Pieces drop from the sky, and the player stands back far enough to see the whole board while playing.

- **Board:** a classic 10-wide board standing vertically, one block deep. Each square of a piece is one full-size Minecraft block, so the board's size comes from the blocks themselves.
- **Depth:** the only depth is the blocks' own. It is a flat board you can walk around, not a 3D playfield.
- **Frame:** open and see-through, like a nether portal frame. The playfield inside is air until pieces land in it.
- **Deployable:** the player places a base block, and the game builds its own frame at a height set by difficulty.
- **Distance play:** the controls work away from the board, so the player can stand back, move closer, or walk around while playing.
- **Spectacle:** pieces fall from high in the sky before entering the board, so the game reads as an event in the world.

## Existing projects and how Blockfall differs

No existing mod builds a giant playable board you can deploy anywhere in the world. The closest projects are fixed maps or games played on a screen.

| Project | What it is | Difference from Blockfall |
| --- | --- | --- |
| [TetrisCraft](https://skinmc.net/project/tetriscraft) | Fabric 26.1.2 mod; game on the pause or main menu screen | Flat screen game, not built in the world |
| [Arcade Mod Reloaded](https://modrinth.com/project/4JoYedxP) | Forge 1.20.1 arcade machine blocks with 6 classic games | Played on a machine's screen; Forge only |
| [Playable Redstone Tetris](https://www.planetminecraft.com/project/playable-redstone-tetris/) (mattbatwings) | Giant board built from redstone | A fixed map, not deployable |
| [Command-block Tetris](https://www.gamerevolution.com/news/594187-minecraft-tetris-minigame-command-blocks) (u/TheSycorax) | 350+ command blocks, pressure-plate controls | A fixed map; controls are in front of the board |
| [Tetris 3D map](https://www.planetminecraft.com/project/tetris-3d/) (2016) | 3D playfield built from 1,589 command blocks, Minecraft 1.10 | Old and obscure; a true 3D playfield |
| [Official Tetris add-on](https://www.minecraft.net/article/line-tetris-add) (Bedrock) | Shapes fall from the sky as resources to mine | Not a playable puzzle; no line clears |

## Game Base block

The Game Base is the one block the player places. Everything else (frame, board, displays) is built from it and removed with it.

**Placing it**

- The board faces the direction the player was facing when placing the base.
- The board stands one block beyond the base, across the player's view. Its bottom frame row is level with the base, and board column 5 is directly behind the base. It needs a clear space 12 wide and up to 27 tall (Easy), counting the frame and the 2 entry rows above it.
- Right-clicking the base opens a setup menu: difficulty, frame style, block theme, landing marker, and Start or Cancel. The choices are saved with the base. While a game is running, right-click shows the score instead. With a Remote, the first right-click links it.
- **Ready, then countdown:** starting builds the board and waits, showing "Ready", so the player can walk into position first. The first game key from the linked Remote starts a 3-2-1 countdown (a note each second, "Go!" at the end), then the first shape drops in.
- Sneak + right-click the base (empty hand or Remote) stops the game: the cells clear and the score is shown, and the frame stays. Sneak + right-click again with no game running puts the board away, leaving just the base.

**Height by difficulty**

A shorter well leaves less room for mistakes, so height is the main difficulty lever. Fall speed also rises with level, as in the classic game.

| Difficulty | Board size (blocks) | Starting level (speed) |
| --- | --- | --- |
| Easy | 10 × 24 | Level 1 (1 row per second) |
| Normal | 10 × 18 | Level 2 (1 row per 0.8 s) |
| Hard | 10 × 14 | Level 5 (1 row per 0.45 s) |
| Custom (later) | 10 × player's choice (not 20) | Player's choice |

Normal is 18 tall rather than the classic 20, and no preset uses 10 × 20 (see "Keeping clear of Tetris's protected look"). The width stays 10 because the shapes are built to fit it.

**Frame styles**

- **Metal frame:** a see-through outline around the board, like a portal frame: a bottom row and two side columns of metal Frame blocks. The top is open so shapes can drop in.
- **Copper frame:** the same shape in copper.
- **Glass frame:** clear glass on all three sides. Drawn as glass display entities over invisible Frame blocks, so it is still a solid frame.
- **Light beams:** lit side columns on a solid metal base. Each side is an invisible Frame block that gives off full light (it lights the board and the area around it), inside a bright white core and a light-blue glass sheath nearly a block wide, both always fully lit. They stop at the top of the board. Real beacon beams can't be widened or cut off, so these are display entities.
- **Base only:** just the metal bottom row, nothing else.
- **Invisible:** nothing but the pieces, for builders who make their own frame or setting.

**Safety and teardown**

- Before building, the base checks that the whole board space is clear and refuses to start if it isn't. It never overwrites the player's blocks.
- Breaking the base removes the frame, board blocks and displays, leaving the area as it was. The base drops itself, and nothing else.
- **Nobody gets stuck:** anyone standing where a cell is about to appear is moved to the front of the board (climbing a block or two if needed) instead of suffocating inside it.
- **Partly unloaded boards:** a board can span two chunks. If any chunk of its area isn't loaded, the base touches nothing and holds the game until a player is back and presses a key.

**Board blocks can't be farmed**

The board is never a source of free blocks, in survival or creative. Locked shapes and the frame are made of Blockfall's own blocks, not real Minecraft blocks:

- **Board Cell block:** one custom block with a "material" setting that reuses vanilla textures, so a cell can look like oak planks, concrete, ore or anything else a theme uses. It is only ever made by the game.
- **Drops nothing:** no item form, no loot table, not in any creative tab, and pick-block gives nothing. Silk Touch and Fortune have nothing to work with.
- **Can't be removed by hand or by the world:** unbreakable like bedrock, blast-proof, not flammable, and pistons can't push or pull it. If a creative player or a command removes one anyway, the game puts it back from its own grid, which is always the true state of the board.
- **The Frame block** follows the same rules.
- **Goes away with the board:** all cells disappear when the game ends, when it is stopped, and when the base is broken. Board Cell and Frame blocks also random-tick: if every chunk their base could be in is loaded and no Game Base there uses their spot (for example after world editing), they remove themselves. With any of those chunks unloaded they leave themselves alone, so a base that simply isn't loaded yet never loses its board.
- **Inventory pieces (future idea):** if the player loads the base with their own blocks, they get back exactly what they put in, never more.

## Pieces and visuals

Each new piece starts high in the sky and drops fast into the top of the board, then switches to normal timed falling. That drop is what sells the board as a giant event in the world.

- **Falling piece:** drawn with block display entities (vanilla since 1.19.4), so it can glide smoothly between rows instead of jumping one block at a time. Each move glides over 3 ticks.
- **Landing:** when a piece locks in place, its display entities are swapped for Board Cell blocks of the same material. The piece looks the same before and after it locks; there is no color change.
- **Line clear:** a full row flashes, breaks with particles and a sound, and the rows above drop down.
- **Next shapes:** the next shape waits just above the top of the board, where the player is already looking; the one after it waits high in the sky. When a shape enters, the next one drops in and the one in the sky drops to the spot just above the board, and a new one appears in the sky. There is no preview box beside the frame.
- **Score, level and lines:** a text display beside the frame on the player's right, 2.5× normal size and always turned to face the viewer. With no game running it shows the last result. Four lines at once is called a **Quad**.
- **Sounds:** a thud when a shape locks (heavier for a hard drop), a chime for line clears that rises with the number of lines, a fanfare for a Quad, the level-up sound, and an anvil at game over.
- **On-screen messages:** the countdown (3, 2, 1 in gold, Go! in green) is drawn about ten times normal text size in the middle of the screen, because when it starts it's the whole focus. Line clears and level ups appear at 4× above the middle; hints and status (paused, linked, too far, board ready) at 2.5× below it. Each pops in and fades out, and shrinks only to fit the screen. Every player near the board sees the countdown and pop-ups. Players without the mod get Minecraft's title for the countdown and the action bar for the rest.
- **Landing marker (optional, off by default):** sparks traced along the outline of where the shape will land (five along every outside edge of the landing cells, on the board's front face), refreshed every 3 ticks. It is not a copy of the piece. *Set in the setup menu, or with `/blockfall marker on|off`.*
- **Game over:** the stack crumbles from the top down, cells breaking with particles and falling away, until the board is empty. The board is never filled in.
- **Block themes:** chosen in the setup menu. Each theme gives every shape a Minecraft material. No theme gives a shape its familiar color from other falling-block games (cyan I, yellow O, purple T and so on).
  - **Builder (default):** I bricks, O prismarine bricks, T oak planks, S purpur, Z lapis block, J honeycomb block, L quartz block, rubble cobbled deepslate.
  - **Concrete:** I red, O light blue, T lime, S orange, Z yellow, J magenta, L cyan, rubble gray.
  - **Wool:** I pink, O blue, T yellow, S red, Z green, J white, L purple, rubble gray.
  - **Terracotta:** I yellow, O cyan, T orange, S red, Z light blue, J lime, L white, rubble brown.
  - **Ore blocks:** I redstone, O diamond, T gold, S lapis, Z emerald, J copper, L iron block, rubble coal block. Cosmetic only, since cells drop nothing. (The first version used the ores themselves, which all looked alike.)
  - **Changing themes:** each theme is one line in `BlockTheme.java` (I, O, T, S, Z, J, L, rubble). A new look is one line in `CellMaterial.java`, named like the vanilla block's id; the build writes the Board Cell's block-state file from that list.
  - **Not offered: Stained Glass.** A Board Cell is a solid block, so glass would render as opaque tinted squares. Terracotta took its place.

## Game rules

These live in the plain Java game logic. All timing is in Minecraft ticks (20 per second), so the game runs in step with the world.

- **Shapes:** the 7 four-block shapes, called I, O, T, S, Z, J and L in code. In game text they are "shapes", never "Tetriminos".
- **Entering:** a new shape enters after a 6-tick delay, which covers its drop from just above the board. T, J and L enter flat side up (point down). Shapes may sit in 2 hidden rows above the board while they enter. Two upcoming shapes are known at a time.
- **Rotation:** Blockfall's own simple system, both directions. A shape turns inside its box. If that spot is blocked, it tries one step sideways each way, then one step up (the I also tries two steps sideways). If all of those are blocked, it doesn't turn.
- **Order of shapes:** a "double bag" of 14 (two of each shape) is shuffled and dealt out, then a new bag starts. The random generator is a single number, so a saved game picks up the same sequence.
- **Fall speed (ticks per row):**

  | Level | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9–10 | 11–12 | 13–14 | 15+ |
  | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
  | Ticks | 20 | 16 | 13 | 11 | 9 | 7 | 6 | 5 | 4 | 3 | 2 | 1 |

  One row per tick (20 rows per second) is as fast as the world can run, so speed stops rising at level 15. The level keeps counting for score.
- **Soft drop:** one row per tick while held, 1 point per row.
- **Hard drop:** falls straight down and locks at once, 2 points per row.
- **Holding left or right:** moves once, then repeats every tick after a 4-tick wait. The client sends key-down and key-up only; the repeat runs on the server.
- **Lock delay:** a landed shape locks after 10 ticks. Moving or turning it resets that, up to 15 times per shape.
- **Line clears:** full rows hold for 10 ticks so the world can play the flash-and-break effect, then the rows above fall.
- **Score:** lines × lines × 100 × level (1 line 100, 2 lines 400, 3 lines 900, a Quad 1600, times the level).
- **Level up:** every 10 lines.
- **Game over:** a new shape can't enter, a shape locks entirely in the hidden rows, or rubble pushes the stack out of the top.
- **Rubble (versus mode):** clearing n lines sends n − 1 rubble rows to the opponent. Each rubble row has one gap in a random column and uses the theme's rubble material.

## Keeping clear of Tetris's protected look

In *Tetris Holding v. Xio Interactive* (D.N.J. 2012), a court found that a clone copied protected parts of Tetris's look, not just its rules. It listed things like the 20-by-10 board, the bright piece colors, the ghost piece, the next-piece display and the pieces' starting orientation, the garbage lines, the color change when pieces lock, and the board filling in at game over. Blockfall keeps the game mechanic and changes how those things look wherever that doesn't change how the game plays. This lowers the risk but isn't legal advice.

| Element | Blockfall | Changed? |
| --- | --- | --- |
| Board size | 10 wide; heights 24, 18, 14; never 20 | Height changed; width kept, since the shapes are built around it |
| Piece colors | Minecraft materials from a theme; no shape gets its familiar color | Changed |
| Ghost piece | Optional landing marker: an outline of sparks, off by default; never a copy of the piece | Changed |
| Next piece | Waits above the board in its drop path (and one more in the sky), not in a box beside the board | Changed |
| Starting orientation | T, J and L enter point down | Changed |
| Color change on lock | None; a cell keeps its material | Changed |
| Game-over fill-in | The stack crumbles away instead | Changed |
| Garbage lines | Rubble rows of a rubble material; n − 1 rule | Look and amounts changed; the mechanic kept |
| Rotation system | Blockfall's own simple turns and kicks | Changed |
| 7 four-block shapes, falling, line clears, levels | Kept | Kept: these are the game itself |

## Survival

**Recipes** (unlocked in the recipe book once you carry redstone):

- **Game Base:** iron ingot, glass, iron ingot / redstone, note block, redstone / three smooth stone.
- **Remote:** redstone torch on top / stone button, iron ingot, stone button / iron ingot at the bottom.

**Rewards** go to the player whose key started the game, if they are within 64 blocks when it ends:

| Earned by | Reward |
| --- | --- |
| Each line cleared | 3 experience |
| Each Quad | 10 more experience |
| Every 20 lines | 1 emerald |

A game that clears no lines earns nothing, so rewards come from skill, not time. The board itself is never a source of blocks.

**High scores:** each board keeps its top 5 (player, score, lines, difficulty), saved with the base and shown on its display between games. A new best gets totem sparkles, fireworks particles and a fanfare, and nearby players see it in chat.

## Controls

The leading choice is a Remote item that turns on dedicated game keys while it is held. This lets the player move freely while playing, which a seated console can't.

| Option | How it works | Strengths | Weaknesses |
| --- | --- | --- | --- |
| Remote + dedicated keys (leading choice) | Holding the Remote activates game keys | Full freedom to move; no clash with normal controls | Needs client keybinds and packets |
| Seated console | Player sits at a console block; movement keys drive the game | Simplest to build | Locks the player in place |
| Physical station | Buttons, levers or a lectern the player clicks | Very Minecraft; fun to watch | Too slow once pieces speed up |

**Remote design**

- **Linking:** right-click a Game Base with the Remote to link them, like a lodestone compass. A linked Remote glints and its tooltip shows the base's position. Each Remote controls the board it is linked to, so several boards can exist at once. Right-clicking the linked base again opens the setup menu, or shows the score if a game is running.
- **Active only while held:** in the main hand, with no menu open. Switching to another item restores all normal controls, and any held key is let go. While the Remote is held it can't break, hit or use anything, except right-clicking a Game Base to link.
- **Default keys (built in stage 4):**
  - Left / Right arrow: move the piece
  - Down arrow: soft drop
  - Up arrow or left click: rotate clockwise
  - Rotate the other way: unbound by default
  - Right click: hard drop
  - Hard drop also has its own key, unbound by default
  - Backspace: pause or carry on (after the 3-2-1 countdown), from anywhere in range; Sneak + Backspace stops a paused game
  - Scroll wheel: rotate (optional; not built yet)
- **Reminder:** while a Remote is in hand, a small box in the bottom-right corner shows the Pause and Stop keys as the player has bound them (or, for an unlinked Remote, how to link it).
- **Rebindable:** every key appears in Minecraft's Controls menu under "Blockfall (while holding a Remote)". Left and right click follow the Attack and Use keys.
- **Range limit:** 64 blocks, so the board can't be played from across the map. The server checks range and the link on every key.

A console block can come later as a cosmetic arcade-station option.

## Technical notes (Fabric)

**Target:** Minecraft Java Edition 26.3 with Fabric API. Versions as of Dec 5, 2026: Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Loom 1.19, Gradle 9.8.2, Java 25. Since 26.1, Minecraft ships without obfuscation, so the mod uses Mojang's own class names and the non-remapping `net.fabricmc.fabric-loom` plugin.

The server owns the whole game. The player's computer only reads keys and sends them on, so the game can't be cheated from the client and everyone sees the same board.

&#91;embedded content: How Blockfall's parts talk to each other\]

- **Keybinds:** registered with Fabric's keybinding API. Each frame, the client checks whether the Remote is in hand before treating a key as a game input. 26.3 replaced GLFW with SDL for input, so key and mouse codes must come from `InputConstants`, never hardcoded numbers.
- **Packets:** a custom payload sent with Fabric's networking API carries the action (move left, rotate, hard drop). The server checks that the player is linked to that board and within range.
- **Display entities:** their setters are private in 26.3, so the mod reaches them with mixin invokers. Every Blockfall display is tagged with its board's position, and the base removes any it doesn't own, so none are left behind after a reload or crash.
- **Smoke test:** the GitHub build also starts a real dedicated server with the mod, places a Game Base, plays a short game, and checks the frame, cells, display entities, crumble and teardown.
- **Timing:** Minecraft runs 20 ticks per second. Fall speed is set in ticks per row, shrinking as the level rises. Display entities have built-in movement smoothing, so the falling piece still looks fluid.
- **Game logic:** kept in the `blockfall-core` module with no Minecraft code, so it can be unit-tested on its own. It is packed inside the mod jar, so players install one file.
- **Saving:** the Game Base's block entity stores the settings, the board's size, and the whole game in progress as one versioned line of text (grid, falling shape, waiting shape, timers, score, level, and both random generators' states). A loaded game carries on exactly as it would have. After a reload the game comes back paused ("Press a game key to continue"); a key gives the 3-2-1 countdown, then play carries on. Held keys aren't saved. A damaged save is logged and ignored, leaving an idle board.
- **Multiplayer:** a mod that adds blocks and items must be installed on every player's computer as well as the server.

## Build roadmap

Build Blockfall in stages, each playable on its own, so every step can be tested in-game before the next one starts.

1. **Project setup:** a Fabric mod project for the target Minecraft version that adds a placeholder Game Base block. *Done Dec 6, 2026: the `blockfall-fabric` module for 26.3, tested in game.*
2. **Game logic on its own:** the board grid, the 7 shapes, rotation, collision, line clears, scoring, timing and rubble (see "Game rules"), written as plain Java and unit-tested outside Minecraft. *Done Dec 5, 2026: the `blockfall-core` module, 44 unit tests.*
3. **Board in the world:** the Board Cell and Frame blocks, and the Game Base building the frame and placing and removing cells as the game runs. Test with simple chat commands for controls. *Done Dec 6, 2026, tested in game.*
4. **Remote and keybinds:** the Remote item, linking, dedicated keys, and client-to-server packets. *Done Dec 6, 2026, tested in game. Sneak + right-click to stop was added after testing.*
5. **Polish the look:** sky drop, smooth falling with display entities, line-clear effects, the next shape waiting in the sky, landing marker, game-over crumble, score display. *Done Dec 7, 2026, tested in game. The ready state and 3-2-1 countdown were added after testing.*
6. **Setup menu:** difficulty, frame style, block theme. *Done Dec 7, 2026 (plus the landing marker option), tested in game.*
7. **Saving and safety:** clear-space check, teardown, removing orphaned cells, and saving a game in progress across world reloads. *Done Dec 7, 2026, also with push-out and a safe pause for partly unloaded boards.*
8. **Extras:** high scores, versus mode, console block, survival recipes. *Survival recipes, rewards, per-board high scores and spectator info built Dec 7, 2026; versus mode and the console block still to come.*
9. **Polish after playtesting:** new frame styles, clearer Base-only edges and landing marker, next shapes nearer the board, ore-block theme, Remote pause key. *Done Dec 8, 2026, tested in game; then the Light beams were lit and given a solid base, a Glass frame was added, and the landing marker went back to (many more) sparks. Pending in-game test.*

## Open decisions and future ideas

**Decisions still open**

- [x] Target Minecraft version and Fabric API version: Java Edition 26.3, Fabric API 0.169.0+26.3
- [x] Survival or creative: both. The Game Base and Remote are craftable, and finished games give rewards (see "Survival").
- [x] Default block theme, and which themes to offer: Builder by default; Concrete, Wool, Terracotta and Ores (see "Block themes")
- [ ] Final default key layout after playtesting
- [x] Whether other players can watch, and see the score: yes. The board, shapes and score display are vanilla blocks and entities everyone sees; the display shows who is playing, and nearby players get chat messages when a game starts and ends.
- [x] Remote range limit: 64 blocks

**Future ideas**

- **Versus mode:** two boards side by side; clearing lines sends rubble rows to the opponent (rules under "Game rules").
- **Inventory pieces:** the player loads the base with blocks, and those are what fall. Cleared lines, and whatever is left when the game ends, come back as items: exactly what was loaded, never more.
- **High-score table** per world. *Built per board instead (top 5 on each board's display); a world-wide table could come later.*
- **Arcade console block** as a cosmetic control station.
- **Custom board sizes** beyond the difficulty presets.

**Naming note:** "Tetris" is a trademark of The Tetris Company, which enforces it. A published version uses its own name (Blockfall is a working title) and its own look, as set out in "Keeping clear of Tetris's protected look". Several small unrelated games are also called Blockfall, so check Modrinth and CurseForge before publishing.
