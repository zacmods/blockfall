# Blockfall

A Fabric mod that builds a giant, playable falling-block board in the Minecraft world. See `Blockfall_Minecraft_Mod_Design_Notes.md` for the design.

Target: Minecraft Java Edition 26.3, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Loom 1.19, Gradle 9.8.2.

## What's here

| Module | Stage | What it is |
| --- | --- | --- |
| `blockfall-core` | 2 (done) | The whole game with no Minecraft code: board, shapes, turning, falling, line clears, score, levels, rubble and game over. Follows "Game rules" in the design notes. |
| `blockfall-fabric` | 1 (to test in game) | The Fabric mod. So far it adds the Game Base block, and packs `blockfall-core` inside its jar. |

## Building

You need **JDK 25** (Minecraft 26.3 requires it). The first run downloads Gradle, Minecraft and Fabric, so it takes a few minutes.

```
./gradlew test                          # run the game-logic unit tests
./gradlew :blockfall-fabric:runClient   # start Minecraft with the mod
./gradlew build                         # build the mod jar
```

The mod jar ends up in `blockfall-fabric/build/libs/blockfall-0.1.0.jar`. To play it outside the dev environment, put it in your `mods` folder along with Fabric API for 26.3.

In IntelliJ IDEA, open the `blockfall` folder as a Gradle project and set the project SDK to Java 25.

## Stage 1 in-game check

1. `./gradlew :blockfall-fabric:runClient`, then create a Creative world.
2. The **Game Base** is in the Tools & Utilities tab and shows the stand-in texture.
3. Place it facing each of the four directions. Its front (the dark window with blocks inside) faces back toward you each time.
4. Right-click it. The action bar says which way it faces and that the Normal board will be 10 × 18. That second number comes from `blockfall-core`, which shows the game logic is packed in.
5. In Survival, break it with a pickaxe and it drops itself. Broken by hand, it drops nothing, like stone.
6. Quit and reload the world. The block keeps its direction.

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
| `block/ModBlocks` | Registers the Game Base and its item, and adds it to the Tools & Utilities tab |
| `block/GameBaseBlock` | The Game Base: remembers which way the player faced, answers right-clicks |
| `client/BlockfallClient` | Client entrypoint, empty until the Remote's keybinds in stage 4 |
| `resources/assets/blockfall/...` | Block states, model, item definition, textures, English text, icon |
| `resources/data/...` | Loot table (drops itself) and the pickaxe tag |
