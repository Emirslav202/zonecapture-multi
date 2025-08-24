# ZoneHUD (Client-only HUD/GUI for Zone Core) — Forge 47.x / MC 1.20.1

**What this is:** a clean, client-only HUD/GUI mod that implements **ClientSyncData, HudOverlay, styles, screens, A11y config** and a narrow **ZoneHudBridge** entry point the Core can call to push **SyncZoneDataMessage** snapshots and **ZoneDeltaMessage** deltas into the client.

> This strictly follows your architecture: Core = logic/network/saving; Client = cache/interpolation/rendering. (See docs in the ZIP and comments in code.)

## Build

- Java 17
- `./gradlew runClient` (dev) or `./gradlew build` (JAR under `build/libs/`).  
  If you don't use the Gradle wrapper, use a recent Gradle 8.x.

## Test without Core (demo)

Press **O** in-game to inject a small **demo snapshot** so you can see the HUD cards immediately. Press **M** to open the Team Selection screen (no-op until Core wires it).

## Integrating with *Core*

On the **client side** of your Core network handlers, call the bridge:

```java
// inside Core's S→C SyncZoneDataMessage handler (client thread)
emirslav.zonehud.net.ZoneHudBridge.onSyncZoneData(rootNbt);

// inside Core's S→C ZoneDeltaMessage handler (client thread)
emirslav.zonehud.net.ZoneHudBridge.onZoneDelta(deltaNbt);
```

This avoids duplicate channel ownership while keeping HUD fully decoupled.

**Messages contract (ICD):** progress is i16 scaled (`p*1000` in [-1000..1000]), owner is i8 (-1/0/1), flags is u8; `schemaVersion` allows soft migrations.

## Files of interest

- `emirslav.zonehud.state.ClientSyncData` — snapshot/delta cache + interpolation.
- `emirslav.zonehud.ui.HudOverlay` — main overlay.
- `emirslav.zonehud.ui.ZoneHudStyleRegistry` — per-mode drawing (STANDARD, KOTH, TUG, CONQUEST, RESOURCE, INFECTED).
- `emirslav.zonehud.net.ZoneHudBridge` — a tiny **bridge** for Core→Client calls.
- `emirslav.zonehud.screens.*` — TeamSelection, RenameTeams (skeletons).
- `emirslav.zonehud.config.GuiHudConfig` — client config (scale/opacity, etc.).
- `emirslav.zonehud.input.Keybinds` — hotkeys (demo snapshot, team selection).

## Notes

- The project is **client-only**; it does not register any network channel, staying out of Core’s ownership.
- World overlays are stubbed (no geometry from Core yet); once Core provides zone shapes/positions, extend `WorldOverlayRenderer` to render contours/beacons/offscreen arrows.
- Styling, colors, and A11y profiles are minimal and easy to extend.

## License

MIT — see `LICENSE`.
