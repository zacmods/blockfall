# Blockfall

A Fabric mod that builds a giant, playable falling-block board in the Minecraft world. See `Blockfall_Minecraft_Mod_Design_Notes.md` for the design.

Target: Minecraft Java Edition 26.3, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Loom 1.19, Gradle 9.8.2.

## What's here

| Module | Stage | What it is |
| --- | --- | --- |
| `blockfall-core` | 2 (done) | The whole game with no Minecraft code: board, shapes, turning, falling, line clears, score, levels, rubble and game over. Follows "Game rules" in the design notes. |
| `blockfall-fabric` | 1, 3, 4 and 5 (done), 6 (to test in game) | The Fabric mod: the Game Base builds a framed board behind itself and runs the game on it, played with the Remote (or `/blockfall` commands). Packs `blockfall-core` inside its jar. |

## Building

You need **JDK 25** (Minecraft 26.3 requires it). The first run downloads Gradle, Minecraft and Fabric, so it takes a few minutes.

```
./gradlew test                          # run the game-logic unit tests
./gradlew :blockfall-fabric:runClient   # start Minecraft with the mod
./gradlew build                         # build the mod jar
```

The mod jar ends up in `blockfall-fabric/build/libs/blockfall-0.1.0.jar`. To play it outside the dev environment, put it in your `mods` folder along with Fabric API for 26.3.

In IntelliJ IDEA, open the `blockfall` folder as a Gradle project and set the project SDK to Java 25.

## Playing with the Remote

1. Get a **Game Base** and a **Remote** from the Tools & Utilities creative tab.
2. Place the Game Base. Right-click it with the Remote to link them; the Remote starts to glint.
3. Right-click the base with the Remote again to open the **setup menu**: Difficulty (Easy 10 × 24, Normal 10 × 18, Hard 10 × 14), Frame (Full, Base only, Invisible), Theme (Builder, Concrete, Wool, Terracotta, Ores) and Landing marker. Press **Start**: the board is built with those choices and waits, and the display beside it says "Ready". The base remembers your choices for next time.
4. Get into position, then press any game key (or right-click) with the Remote. A 3-2-1 countdown plays, then the shapes start falling. While you hold the Remote:

| Control | Default |
| --- | --- |
| Move left / right (hold to repeat) | Left / Right arrow |
| Soft drop (hold) | Down arrow |
| Rotate clockwise | Up arrow or left click |
| Rotate counterclockwise | Unbound |
| Hard drop | Right click (or its own key, unbound) |

**Stopping:** sneak and right-click the Game Base (empty hand or Remote). If the board is still waiting for its first key, this cancels the start. The game ends, the cells clear and you see the score; the frame stays for the next game. Sneak and right-click again to put the board away, leaving just the base. Breaking the base also removes everything, and the base drops itself.

WASD, jumping and the mouse still work, so you can walk around while playing. Rebind the keys in Options > Controls > Key Binds, under "Blockfall (while holding a Remote)". The Remote works up to 64 blocks from its base.

## Test commands

Still available alongside the Remote. Each acts on the Game Base nearest you, within 64 blocks.

| Command | What it does |
| --- | --- |
| `/blockfall start [easy\|normal\|hard]` | Build the board if needed and get it ready (the base's saved difficulty if left out); any move command then starts the countdown |
| `/blockfall stop` | End the game; the cells disappear, the frame stays |
| `/blockfall pause`, `/blockfall resume` | Freeze and unfreeze the game |
| `/blockfall status` | Score, lines and level |
| `/blockfall marker on\|off` | Show where the shape will land (until the setup menu) |
| `/blockfall left`, `right`, `down`, `rotate`, `rotateback`, `drop` | One move each; ignored while paused |

## Stage 6 in-game check

1. Right-click a Game Base (empty hand or linked Remote): the Blockfall setup menu opens with Difficulty, Frame, Theme and Landing marker, and Start and Cancel.
2. Click each option to cycle it. Cancel closes the menu and changes nothing.
3. Pick Easy, Full frame, Concrete and press Start: a tall board (24 rows) with a full frame. Play a little; the shapes are concrete colors, in the falling shape and once locked.
4. Stop (sneak + right-click), open the menu, pick Hard and Base only: the board is rebuilt 14 rows tall with only a bottom row, and faint sparkles mark the side walls.
5. Try Invisible: no frame blocks at all; shapes rest on thin air at the bottom row.
6. Try Wool, Terracotta and Ores. Ore cells can't be mined and drop nothing.
7. Turn Landing marker on in the menu: sparks show where the shape will land.
8. Reopen the menu: it shows your last choices. Save, quit and reload: still remembered.
9. During a game, right-clicking the base shows the score instead of the menu.

Known for now: games aren't saved over a reload, and standing inside the playfield when a shape lands there can suffocate you. Both are handled in stage 7.

## How the mod will use it

```java
BlockfallGame game = BlockfallGame.create(Difficulty.NORMAL, seed);
game.start();

// From the Remote's packets:
game.press(Input.LEFT);
game.release(Input.LEFT);

// Once per server tick, from the Game Base's block entity:
game.tick();
for (GameEvent e : game.drainEvents()) {
    switch (e) {
        case GameEvent.PieceSpawned s  -> { /* drop display entities from the sky; move the waiting shape */ }
        case GameEvent.PieceMoved m    -> { /* glide display entities to m.cells() */ }
        case GameEvent.PieceLocked l   -> { /* swap display entities for Board Cell blocks */ }
        case GameEvent.LinesCleared c  -> { /* flash and break c.rows(); send c.rubbleToSend() in versus */ }
        case GameEvent.RowsCollapsed r -> { /* redraw the stack from game.board() */ }
        case GameEvent.LevelUp u       -> { /* update the level display */ }
        case GameEvent.RubbleAdded a   -> { /* redraw the stack from game.board() */ }
        case GameEvent.GameOver o      -> { /* crumble the stack, then remove every cell */ }
    }
}
```

- Coordinates: x is 0 to 9 left to right, y is 0 at the bottom and points up, like Minecraft. Rows at or above `board().visibleHeight()` are the hidden entry rows above the frame.
- `game.board()` is always the true board. If a Board Cell goes missing from the world, put it back from here.
- Call `setPaused(true)` when any of the board's chunks unloads, and `releaseAll()` when the player puts the Remote away or walks out of range.
- `landingCells()` gives the cells for the optional landing marker; `nextShapes()` gives the shape waiting in the sky.

## Continuous build

Every push to `main` builds on GitHub (Actions tab), runs the unit tests, and runs a smoke test on a real dedicated server: it places a Game Base, plays a short game and checks the world. The jar, build log and server log are saved to the `builds` branch. If `.github/inspect.txt` lists Minecraft classes (or `files:<regex>` lines), the build also saves their members (or matching jar paths) to `api-dump.txt`. That's how the mod is written against the real 26.3 API; remove the file afterwards so normal builds skip it.

## Files in blockfall-core

| File | What it does |
| --- | --- |
| `BlockfallGame` | The game: phases, timing, input, locking, scoring |
| `Board` | The grid of locked cells; full rows, collapsing, rubble |
| `Shape` | The 7 shapes, their entering orientation and turns |
| `ActivePiece` | The falling shape's position and rotation |
| `DoubleBagRandomizer`, `SplitMix64` | Shape order and randomness, with savable state |
| `GameRules`, `Difficulty`, `GameSettings` | Timings, fall-speed table, board presets |
| `GameEvent` | What happened each tick, for the world to show |
| `Input`, `Cell`, `Pos` | Small value types |

## Files in blockfall-fabric

| File | What it does |
| --- | --- |
| `Blockfall` | Main entrypoint: registers blocks; `Blockfall.id(...)` makes `blockfall:` identifiers |
| `block/ModBlocks` | Registers the Game Base (with item), Board Cell and Frame blocks, and the creative tab entry |
| `block/GameBaseBlock` | The Game Base: remembers which way the player faced; right-click starts a game or shows the score |
| `block/BoardCellBlock`, `block/CellMaterial` | Board squares; each borrows a vanilla block's look (Builder theme). No item, no drops |
| `block/entity/GameBaseBlockEntity` | Builds the frame, runs the game each tick, keeps the world in step with the grid, tears down |
| `block/entity/ModBlockEntities` | Registers the Game Base block entity |
| `game/BoardGeometry` | Maps board squares to world positions from the base and its facing |
| `game/LoadedBases` | Finds the Game Base nearest a player, for commands |
| `command/BlockfallCommands` | The `/blockfall` test commands |
| `game/BoardSettings`, `game/BlockTheme`, `game/FrameStyle` | The setup choices, saved with the base; theme palettes; frame styles |
| `network/OpenSetupPayload`, `network/ApplySetupPayload`, `network/SetupNetworking` | Opening the menu, and checking and applying its choices on the server |
| `client/SetupScreen` | The setup menu screen |
| `game/BoardVisuals` | Falling and waiting shapes (display entities), sky drop, line-clear and crumble effects, sounds, score text, landing marker |
| `mixin/*Accessor` | Reach Display entity setters that are private in 26.3 |
| `SmokeTest` | Server smoke test, active only when BLOCKFALL_SMOKE_TEST is set (CI) |
| `item/ModItems`, `item/RemoteLink` | The Remote item, and the link (dimension + position) it stores, with its tooltip |
| `network/RemoteInputPayload` | The key down/up packet from client to server |
| `network/RemoteControl` | Server side of the Remote: checks every key report; blocks breaking and using while holding it |
| `client/RemoteKeys` | Client side: the six key mappings, left/right click capture, sends key down/up |
| `client/BlockfallClient` | Client entrypoint: sets up the Remote's keys |
| `resources/assets/blockfall/...` | Block states, model, item definition, textures, English text, icon |
| `resources/data/...` | Loot table (drops itself) and the pickaxe tag |
