# Blockfall

A Fabric mod that builds a giant, playable falling-block board in the Minecraft world. See `Blockfall_Minecraft_Mod_Design_Notes.md` for the design.

Target: Minecraft Java Edition 26.3, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Loom 1.19, Gradle 9.8.2.

## What's here

| Module | Stage | What it is |
| --- | --- | --- |
| `blockfall-core` | 2 (done) | The whole game with no Minecraft code: board, shapes, turning, falling, line clears, score, levels, rubble and game over. Follows "Game rules" in the design notes. |
| `blockfall-fabric` | 1 (done), 3 (to test in game) | The Fabric mod: the Game Base builds a framed board behind itself and runs the game on it, controlled by `/blockfall` commands for now. Packs `blockfall-core` inside its jar. |

## Building

You need **JDK 25** (Minecraft 26.3 requires it). The first run downloads Gradle, Minecraft and Fabric, so it takes a few minutes.

```
./gradlew test                          # run the game-logic unit tests
./gradlew :blockfall-fabric:runClient   # start Minecraft with the mod
./gradlew build                         # build the mod jar
```

The mod jar ends up in `blockfall-fabric/build/libs/blockfall-0.1.0.jar`. To play it outside the dev environment, put it in your `mods` folder along with Fabric API for 26.3.

In IntelliJ IDEA, open the `blockfall` folder as a Gradle project and set the project SDK to Java 25.

## Test commands (until the Remote in stage 4)

Each command acts on the Game Base nearest you, within 64 blocks.

| Command | What it does |
| --- | --- |
| `/blockfall start [easy\|normal\|hard]` | Build the board if needed and start a game (Normal if left out) |
| `/blockfall stop` | End the game; the cells disappear, the frame stays |
| `/blockfall pause`, `/blockfall resume` | Freeze and unfreeze the game |
| `/blockfall status` | Score, lines and level |
| `/blockfall left`, `right`, `down` | Move the shape one step |
| `/blockfall rotate`, `rotateback` | Turn clockwise or counterclockwise |
| `/blockfall drop` | Hard drop |

Typing is slow, so start on Easy (one row per second) and use the Up arrow in chat to repeat a command. Moves typed while paused are ignored.

## Stage 3 in-game check

1. Place a Game Base on open flat ground and stand in front of it. Right-click it. A frame (bottom row and two sides, open top) appears one block beyond the base, across your view, and a game starts on Normal.
2. Shapes appear at the top and fall, drawn as blocks: bricks, prismarine, oak, purpur, lapis, honeycomb and quartz.
3. `/blockfall left`, `right`, `rotate` and `drop` move the shape. Fill a row and it flashes (sea lantern) for half a second, then disappears and the rows above fall.
4. Let the stack reach the top. Chat shows "game over" with the score, and every cell disappears.
5. Try to break a cell or the frame in Survival: nothing happens. In Creative, a broken cell comes back at once, the frame within a second, and nothing drops.
6. Place a block inside the playfield during a game. It breaks and drops as an item.
7. Put a block somewhere the board would go, break the base, place it again and right-click. It refuses and says where the obstacle is.
8. Break the Game Base. The frame and all cells disappear, leaving air.
9. Start a game, save and quit, and reload. The leftover board is removed (saving a game comes in stage 7).

Known for now: standing inside the playfield when a shape lands there can suffocate you (handled in stage 7).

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
| `client/BlockfallClient` | Client entrypoint, empty until the Remote's keybinds in stage 4 |
| `resources/assets/blockfall/...` | Block states, model, item definition, textures, English text, icon |
| `resources/data/...` | Loot table (drops itself) and the pickaxe tag |
