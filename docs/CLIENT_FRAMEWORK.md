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

## Integration boundary

The framework intentionally does not call desktop LWJGL APIs. Implement `HudCanvas` using the GUI/render APIs already used by the game workspace, then call:

- `ClientBootstrap#getModules()` during client initialization.
- `ModuleManager#tick(deltaSeconds)` once per client frame.
- `ModuleManager#renderHud(canvas, deltaSeconds)` in the HUD render stage.
- `ModuleManager#onKeyPressed(keyCode)` from the existing key-input path.
- `ClientBootstrap#onWorldUnload()` when leaving a world.

Do not register these callbacks from a worker thread. Use the existing client lifecycle and input hooks.

## Persistence

`config/client/default-config.json` documents the initial schema. Browser-session persistence should be wired through the Eaglercraft virtual filesystem/storage adapter already present in the target. Keep the storage adapter behind a small interface; do not use Java desktop filesystem APIs.

## Build validation

Run the workspace's documented Java check:

```sh
./gradlew :game:compileJava --console=plain --no-daemon
```

A successful Java compile does not by itself produce the standalone HTML. Use the repository's patcher/CLI build path described in `GUIDE.md`, with the official 26.2 input files and the required memory budget.
