# Zone Capture Mod — Forge 1.20.1 (FG 6, Forge 47+)

Multi-module mod:
- **core** — server/logic/network (no client imports)
- **client** — HUD/GUI, depends on `core`

> Java 17 is required. Forge 1.20.1 (47.0.0+) / ForgeGradle 6.0+.

## Quick build

Option A (system Gradle 8.6+):
```bash
gradle build
```

Option B (Gradle wrapper):
1. If you want the wrapper files, run this once from the project folder (requires a local Gradle install):
   ```bash
   gradle wrapper --gradle-version 8.6
   ```
2. Then build:
   ```bash
   ./gradlew build
   ```

Artifacts:
- `core/build/libs/zonecore-<version>.jar` (server+common)
- `client/build/libs/zonehud-<version>.jar` (client, depends on core)

Place both jars into the `mods/` folder on the client. On a dedicated server, only `zonecore` is required.

## What’s implemented (MVP)
- Core mod id: `zonecore`, Client mod id: `zonehud`.
- `ZoneManager` as `SavedData`, `CaptureZone`, basic `/zone` commands (`list`, `create` a tiny cuboid around player).
- Network channel and S→C `SyncZoneDataMessage` with schemaVersion=1 and simple zone snapshot (progress scaled to i16).
- Client cache `ClientSyncData` + a minimal HUD overlay drawing a STANDARD progress bar for the first visible zone.
- Clean split: no client imports in `core`, client-only code is under `zonehud` and gated by `Dist.CLIENT` subscribers.

## How to test quickly
1. Import into IntelliJ IDEA (Gradle project).
2. Run the `runClient` or `runServer` tasks that FG sets up (or use your run configs).  
3. In-game, use `/zone create Test` to create a small capture zone around your player.
4. HUD shows a simple bar (STANDARD style) with owner/progress (client side).

## License
MIT
