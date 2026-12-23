# Blockfall

A Fabric, NeoForge and Forge mod that builds a giant, playable falling-block board in the Minecraft world.

Target: Minecraft Java Edition 26.4, Fabric Loader 0.20.1, Fabric API 0.169.2+26.4, Loom 1.19, Gradle 9.8.2.
NeoForge: 26.4.1.4-beta (Minecraft 26.4.1), ModDevGradle 2.0.151.
Forge: 67.0.8 (Minecraft 26.4), ForgeGradle 7.

## What's here

| Module | Stage | What it is |
| --- | --- | --- |
| `blockfall-core` | 2 (done) | The whole game with no Minecraft code: board, shapes, turning, falling, line clears, score, levels, rubble and game over. |
| `blockfall-fabric` | 1 to 8 in part (done); polish round (to test in game) | The Fabric mod: the Game Base builds a framed board behind itself and runs the game on it, played with the Remote (operators can also use `/blockfall` commands). Packs `blockfall-core` inside its jar. Nearly all of its code is plain Minecraft code that the NeoForge and Forge mods share. |
| `blockfall-neoforge` | New (to test in game) | The NeoForge mod. It compiles the same Java files and resources as `blockfall-fabric` (all but the two Fabric entrypoints) plus its own two entrypoints, so a change to the game only needs making once. Packs `blockfall-core` inside its jar. |
| `blockfall-forge` | New (to test in game) | The Forge mod, built the same way as `blockfall-neoforge`: the shared files from `blockfall-fabric` plus Forge's own two entrypoints. Packs `blockfall-core` inside its jar. |

## Building

You need **JDK 25** (Minecraft 26.4 requires it). The first run downloads Gradle, Minecraft and Fabric, so it takes a few minutes.

```
./gradlew test                          # run the game-logic unit tests
./gradlew :blockfall-fabric:runClient   # start Minecraft with the Fabric mod
./gradlew :blockfall-neoforge:runClient # start Minecraft with the NeoForge mod
./gradlew :blockfall-forge:runClient    # start Minecraft with the Forge mod
./gradlew build                         # build all three mod jars
```

The Fabric jar ends up in `blockfall-fabric/build/libs/blockfall-1.0.0+26.4.jar`. To play it outside the dev environment, put it in your `mods` folder along with Fabric API for 26.4.

The NeoForge jar ends up in `blockfall-neoforge/build/libs/blockfall-neoforge-1.0.0+26.4.jar`. Put it in the `mods` folder of a NeoForge install; it needs nothing else. On 26.4 it needs NeoForge 26.4.1.4-beta or newer (so Minecraft 26.4.1), because NeoForge's 26.4 builds are still betas that change from build to build.

The Forge jar ends up in `blockfall-forge/build/libs/blockfall-forge-1.0.0+26.4.jar`. Put it in the `mods` folder of a Forge install; it needs nothing else. It is built and tested against Forge 67.0.8 for Minecraft 26.4. Forge makes a separate build for each hotfix (26.4.1 is Forge 68), and the jar's `mods.toml` accepts those too, but only 26.4 is tested.

In IntelliJ IDEA, open the `blockfall` folder as a Gradle project and set the project SDK to Java 25. IntelliJ shows each source folder under one module only, so the shared files appear under `blockfall-fabric`; edit them there. The NeoForge and Forge entrypoints in `blockfall-neoforge` and `blockfall-forge` may show the shared classes in red in the editor, but Gradle builds them fine.

## Playing with the Remote

1. Get a **Game Base** and a **Remote**: from the Tools & Utilities creative tab, or crafted in Survival (the recipes unlock once you carry redstone):

   ```
   Game Base                         Remote
   iron   glass       iron           .       redstone torch  .
   redst. note block  redst.         button  iron ingot      button
   smooth stone x3                   .       iron ingot      .
   ```

2. Place the Game Base. Right-click it with the Remote to link them; the Remote starts to glint.
3. Right-click the base with the Remote again to open the **setup menu**: Difficulty (Easy 10 × 24, Normal 10 × 18, Hard 10 × 14), Frame (Metal, Copper, Glass, Light beams, Base only, Invisible), Theme (Builder, Concrete, Wool, Terracotta, Ore blocks) and Landing marker. Press **Start**: the board is built with those choices and waits, and the display beside it says "Ready". The base remembers your choices for next time.
4. Get into position, then press any game key (or right-click) with the Remote. A 3-2-1 countdown plays, then the shapes start falling. While you hold the Remote:

| Control | Default |
| --- | --- |
| Move left / right (hold to repeat) | Left / Right arrow |
| Soft drop (hold) | Down arrow |
| Rotate clockwise | Up arrow or left click |
| Rotate counterclockwise | Unbound |
| Hard drop | Right click (or its own key, unbound) |
| Pause / carry on (after a 3-2-1) | Backspace, from anywhere in range |
| Stop a paused game | Sneak + Backspace |

**Pausing:** press Backspace with the Remote, from anywhere within 64 blocks. Press it again (or any game key) to carry on after a 3-2-1 countdown, so you have time to get back into position. A paused game stays paused if you quit and reload. Sneak + Backspace stops a paused game.

**Stopping at the base:** sneak and right-click the Game Base (empty hand or Remote). If the board is still waiting for its first key, this cancels the start. The game ends, the cells clear and you see the score; the frame stays for the next game. Sneak and right-click again to put the board away, leaving just the base. Breaking the base also removes everything, and the base drops itself.

While you hold a Remote, a small reminder in the bottom-right corner of the screen shows your Pause and Stop keys (or how to link the Remote).

WASD, jumping and the mouse still work, so you can walk around while playing. Rebind the keys in Options > Controls > Key Binds, under "Blockfall (while holding a Remote)". The Remote works up to 64 blocks from its base.

## Commands

For operators (in single-player, that means cheats are on), alongside the Remote. Each acts on the Game Base nearest you, within 64 blocks.

| Command | What it does |
| --- | --- |
| `/blockfall start [easy\|normal\|hard]` | Build the board if needed and get it ready (the base's saved difficulty if left out); any move command then starts the countdown |
| `/blockfall stop` | End the game; the cells disappear, the frame stays |
| `/blockfall pause`, `/blockfall resume` | Freeze and unfreeze the game |
| `/blockfall status` | Score, lines and level |
| `/blockfall marker on\|off` | Show where the shape will land (until the setup menu) |
| `/blockfall left`, `right`, `down`, `rotate`, `rotateback`, `drop` | One move each; ignored while paused |

## Rewards and high scores

When a game ends, the player whose key started it (if within 64 blocks) gets 3 experience per line, 10 more per Quad, and an emerald for every 20 lines. Each board keeps a top-5 high-score table, shown on its display between games; a new best gets a celebration. Everyone nearby sees the board, the score display (which also shows who is playing), and chat messages when a game starts and ends.

## Changing themes

Each theme is one line in `blockfall-fabric/src/main/java/com/zacmods/blockfall/fabric/game/BlockTheme.java`, listing the material for I, O, T, S, Z, J, L and rubble. To use a block that isn't there yet, add a line to `CellMaterial.java` named like the vanilla block's id (e.g. `PINK_WOOL(Blocks.WOOL.pink())` for `minecraft:pink_wool`). The build writes the Board Cell's block-state file from that list, so nothing else needs editing. Push to `main` and the jar is built for you.

## Latest in-game check

1. Setup menu > Frame > **Base only**: just the metal bottom row, no lines or sparkles up the sides.
2. Start a game and press a key: 3, 2, 1 (gold) and Go! (green) fill the middle of your screen, about ten times normal text size. A friend standing near the board sees it too.
3. Clear lines and level up: "2 lines +400", "Quad! +1600", "Level 3" appear large, above the middle of the screen.
4. Pause with Backspace, link a Remote, walk too far away: those messages appear in large text below the middle and stay a few seconds.
5. Hold a linked Remote: the bottom-right corner shows "Pause / continue: Backspace" and "Stop: Sneak + Backspace (while paused)". Rebind Pause in Controls and the hint follows. An unlinked Remote shows how to link it instead.
6. Light beams, Glass and the landing marker sparkles are unchanged.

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

Every push to `main` or a `26.*` branch builds all three jars on GitHub (Actions tab), runs the unit tests, and runs a smoke test on a real dedicated server, Fabric, then NeoForge, then Forge, twice each: the first run places a Game Base, plays, checks the world, and leaves a game running as it saves and stops; the second run starts the same world and checks the game came back. For Forge it also checks the jar has its `mods.toml`, `pack.mcmeta` and Mixin config. The jars, build log and server logs are saved to the `builds` branch (`builds-<branch>` for other branches). If `.github/inspect.txt` lists Minecraft classes (or `files:<regex>` lines), the build also saves their members (or matching jar paths) to `api-dump.txt`. That's how the mod is written against the real 26.4 API; remove the file afterwards so normal builds skip it.

## Files in blockfall-core

| File | What it does |
| --- | --- |
| `BlockfallGame` | The game: phases, timing, input, locking, scoring; `save()`/`load()` as one line of text |
| `Rewards`, `HighScores` | What a finished game earns; a board's top-5 table |
| `Board` | The grid of locked cells; full rows, collapsing, rubble |
| `Shape` | The 7 shapes, their entering orientation and turns |
| `ActivePiece` | The falling shape's position and rotation |
| `DoubleBagRandomizer`, `SplitMix64` | Shape order and randomness, with savable state |
| `GameRules`, `Difficulty`, `GameSettings` | Timings, fall-speed table, board presets |
| `GameEvent` | What happened each tick, for the world to show |
| `Input`, `Cell`, `Pos` | Small value types |

## Files in blockfall-fabric

Everything here is shared with the NeoForge and Forge mods except `BlockfallFabric` and `client/BlockfallFabricClient`. Those two (and NeoForge's and Forge's two each) are the only files that use a loader's own API: they register things and pass the loader's events and packets to the shared code. The package is still named `...fabric` for that history.

| File | What it does |
| --- | --- |
| `BlockfallFabric` | Fabric entrypoint: installs the Fabric hooks, registers blocks, items, packets, commands, the creative tab and the click guards |
| `Blockfall` | The mod id and logger; `Blockfall.id(...)` makes `blockfall:` identifiers |
| `platform/Platform`, `client/ClientPlatform` | The few things the shared code asks of the loader (send a packet, make a block entity type, register a key), filled in by each entrypoint |
| `block/ModBlocks` | Registers the Game Base, Board Cell and Frame blocks (the Game Base's item is in `item/ModItems`) |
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
| `client/BigMessages` | Draws the huge countdown and big pop-ups on the HUD |
| `game/BoardOwnership` | Finds Board Cell and Frame blocks whose Game Base is gone, so they remove themselves |
| `block/FrameBlock` | The frame block; random ticks remove orphans |
| `game/BoardVisuals` | Falling and waiting shapes (display entities), sky drop, line-clear and crumble effects, sounds, score text, landing marker |
| `mixin/*Accessor` | Reach Display entity setters that are private in 26.3 |
| `SmokeTest` | Server smoke test, active only when BLOCKFALL_SMOKE_TEST is set (CI); every loader runs it |
| `item/ModItems`, `item/ModComponents`, `item/RemoteLink` | The Remote and Game Base items; the link (dimension + position) a Remote stores, with its tooltip. Blocks, items and the link component are registered in separate classes because Forge only takes each kind while it registers that kind |
| `network/RemoteInputPayload` | The key down/up packet from client to server |
| `network/BigMessagePayload`, `network/Popups` | Big on-screen messages: countdown, pop-ups and info, with fallbacks |
| `network/RemoteControl` | Server side of the Remote: checks every key report; blocks breaking and using while holding it |
| `client/RemoteKeys` | Client side: the six key mappings, left/right click capture, sends key down/up |
| `client/BlockfallFabricClient` | Fabric client entrypoint: installs the client hooks, sets up the Remote's keys, HUD layers and packet receivers |
| `resources/assets/blockfall/...` | Block states, model, item definition, textures, English text, icon |
| `resources/data/...` | Loot table (drops itself) and the pickaxe tag |

## Files in blockfall-neoforge

| File | What it does |
| --- | --- |
| `build.gradle` | Builds with ModDevGradle from `blockfall-fabric`'s sources and resources (minus `fabric.mod.json` and the two Fabric entrypoints) and `blockfall-core`'s sources |
| `neoforge/BlockfallNeoForge` | NeoForge entrypoint: installs the NeoForge hooks; registers blocks, items and the block entity during NeoForge's register events; packets, commands, the creative tab and the click guards |
| `neoforge/BlockfallNeoForgeClient` | NeoForge client entrypoint: key mappings, HUD layers, client packet handlers, the Remote's tick |
| `templates/META-INF/neoforge.mods.toml` | NeoForge's mod description (versions filled in from `gradle.properties`) |

## Files in blockfall-forge

| File | What it does |
| --- | --- |
| `build.gradle` | Builds with ForgeGradle 7 from the same shared sources and resources as NeoForge (minus `fabric.mod.json`, `blockfall.mixins.json` and the two Fabric entrypoints); names the Mixin config in the jar's manifest and in the dev runs |
| `forge/BlockfallForge` | Forge entrypoint: installs the Forge hooks; one optional packet channel for all five packets; registers blocks, items and the block entity during Forge's register events; commands, the creative tab and the click guards |
| `forge/BlockfallForgeClient` | Forge client side (set up only on the client): key mappings, HUD layers, client packet handlers, the Remote's tick |
| `templates/META-INF/mods.toml`, `templates/pack.mcmeta` | Forge's mod description and the resource pack description it needs to load the mod's assets and data (versions and pack format filled in from `gradle.properties`) |
| `resources/blockfall.forge.mixins.json` | The same three Display accessors as on Fabric, at the Java level Forge's Mixin (0.8.7) knows |

## Minecraft versions

Each jar works with one Minecraft version (and that version's hotfixes, like 26.4.1). The jar name ends in the version it's for.

| Minecraft | Branch | Jar name ends in | NeoForge | Forge |
|---|---|---|---|---|
| 26.4 | `main` | `+26.4.jar` | 26.4.1.4-beta and newer (Minecraft 26.4.1) | 67.0.8 and newer (built on the `26.4-forge` branch) |
| 26.3 | `26.3` | `+26.3.jar` | 26.3.0.119 and newer | 66.1.13 and newer (`26.3-forge`) |
| 26.2 | `26.2` | `+26.2.jar` | 26.2.0.95 and newer | 65.1.10 and newer (`26.2-forge`) |
| 26.1 (26.1 to 26.1.2) | `26.1` | `+26.1.jar` | 26.1.2.130 and newer (Minecraft 26.1.2) | 64.1.8 and newer (Minecraft 26.1.2; `26.1-forge`) |

To build an older version, check out its branch and run `./gradlew build`, or run the build on that branch from the Actions tab. On the version branches, every push builds automatically and saves its results to `builds-<branch>` (for example `builds-26.2`).

When the next Minecraft version comes out, first copy `main` to a branch named after the current version (for example `26.4`), then update `main` to the new version. Players on older versions can keep using the older files on CurseForge.
