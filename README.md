# Blockfall

A Fabric mod that builds a giant, playable falling-block board in the Minecraft world. See `Blockfall_Minecraft_Mod_Design_Notes.md` for the design.

Target: Minecraft Java Edition 26.3, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Loom 1.19, Gradle 9.8.2.

## What's here

| Module | Stage | What it is |
| --- | --- | --- |
| `blockfall-core` | 2 (done) | The whole game with no Minecraft code: board, shapes, turning, falling, line clears, score, levels, rubble and game over. Follows "Game rules" in the design notes. |
| `blockfall-fabric` | 1, 3 and 4 (done), 5 (to test in game) | The Fabric mod: the Game Base builds a framed board behind itself and runs the game on it, played with the Remote (or `/blockfall` commands). Packs `blockfall-core` inside its jar. |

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
3. Right-click the base with the Remote again. The board is built and waits: the display beside it says "Ready".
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
| `/blockfall start [easy\|normal\|hard]` | Build the board if needed and get it ready (Normal if left out); any move command then starts the countdown |
| `/blockfall stop` | End the game; the cells disappear, the frame stays |
| `/blockfall pause`, `/blockfall resume` | Freeze and unfreeze the game |
| `/blockfall status` | Score, lines and level |
| `/blockfall marker on\|off` | Show where the shape will land (until the setup menu) |
| `/blockfall left`, `right`, `down`, `rotate`, `rotateback`, `drop` | One move each; ignored while paused |

## Stage 5 in-game check

1. Right-click the base with the Remote: the board is built and says "Ready", and nothing falls. Walk to where you want to play and press a game key: "3", "2", "1" with a note each, then "Go!". The next shape appears high above the board with a puff, then drops in fast and becomes the falling shape. A new next shape appears up top.
2. The falling shape glides down row by row instead of jumping, and glides when you move or rotate it.
3. When it lands there's a thud (heavier for a hard drop), and it becomes solid blocks that look the same.
4. Clear a line: the row sparkles and turns to sea lantern with a chime, then bursts apart and the rows above fall. Clear four at once for a Quad and a fanfare.
5. The score, lines and level float beside the frame on your right and turn to face you as you walk around.
6. Reach 10 lines: the level-up sound plays and the shapes fall faster.
7. `/blockfall marker on`: small sparks mark where the shape will land. `/blockfall marker off` hides them.
8. Let the stack reach the top (or sneak + right-click to stop): the stack crumbles away from the top, row by row, and the text shows your final result.
9. Save and quit mid-game, then reload: no floating shapes or text are left behind (the board itself is removed until stage 7).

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

Every push to `main` builds on GitHub (Actions tab), runs the unit tests, and runs a smoke test on a real dedicated server: it places a Game Base, plays a short game and checks the world. The jar, build log and server log are saved to the `builds` branch. If `.github/inspect.txt` lists Minecraft classes, the build also saves their members to `api-dump.txt`, which is how the mod is written against the real 26.3 API.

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
