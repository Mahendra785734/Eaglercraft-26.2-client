# Client utility/HUD framework (initial integration layer)

This branch adds a TeaVM-friendly client module foundation under `game/src/main/java/client`.

## Included in this phase

- Explicit module registration and lifecycle dispatch (no reflection or background threads).
- Typed boolean, numeric and mode settings with validation.
- A required per-module `Animation` setting.
- Delta-time animation helpers with a 50 ms frame-delta cap, Cubic Bezier, OutExpo, BackOut and spring motion.
- A renderer interface that can be implemented by the Eaglercraft GUI/WebGL 2 pipeline.
- Initial safe HUD modules: Coordinates, CPS Counter, Speedometer, Zoom, Fullbright, Keystrokes, Crosshair+, Notifications and ArrayList.
- A starter Frost Glass theme/config layout.
- All 120 requested module names registered across Combat HUD & Mechanics, Movement & Navigation, Player & Inventory, Misc & Atmosphere, Client & UI, and Render & Visuals. Every catalog entry has a keybind, description, Animation setting, and validated baseline settings; the default JSON includes all 120 entries.
- Special settings for Zoom (OutExpo), ArrayList (Slide/Bounce/Scale and Chroma Wave/Gradient Flow/Glow/Shimmer), JumpCircle (Ripple/Wave/Star), and SwingAnimation (Smooth/Spin/Exhibition).

## Integration boundary

The framework intentionally does not call desktop LWJGL APIs. Implement `HudCanvas` using the GUI/render APIs already used by the game workspace, then call:

- `Minecraft#clientBootstrap` owns the module registry.
- `Minecraft#tick()` dispatches module ticks.
- `Gui#extractRenderState(...)` renders enabled HUD modules through `MinecraftHudCanvas` and Eaglercraft's `GuiGraphicsExtractor`.
- `KeyboardHandler#keyPress(...)` dispatches module keybinds when no screen or overlay is consuming input.
- `Minecraft#disconnect(...)` disables modules when a world is actually being torn down.

Do not register these callbacks from a worker thread. Use the existing client lifecycle and input hooks.

## Persistence

`config/client/default-config.json` documents the initial schema. Browser-session persistence should be wired through the Eaglercraft virtual filesystem/storage adapter already present in the target. Keep the storage adapter behind a small interface; do not use Java desktop filesystem APIs.

## Build validation

Run the workspace's documented Java check:

```sh
./gradlew :game:compileJava --console=plain --no-daemon
```

A successful Java compile does not by itself produce the standalone HTML. Use the repository's patcher/CLI build path described in `GUIDE.md`, with the official 26.2 input files and the required memory budget.


## Module behavior status

The requested catalog is now present and configurable, but catalog registration is not the same as a finished implementation. Modules that need world, entity, input, inventory, camera, or render data remain inactive until their specific adapters are connected to the existing Eaglercraft code. The initial Coordinates, CPS Counter, Speedometer and Keystrokes HUD classes expose data setters; those setters still need to be fed from the game lifecycle. StepAssist and AutoTool are intended for local/single-player use only. Visual information modules must respect server rules and must not use packet manipulation, hidden server data, or anti-cheat bypasses.
