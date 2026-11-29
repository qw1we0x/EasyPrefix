# EasyPrefix — Minecraft 26.3 / Fabric

This is a development scaffold reconstructed from the feature specification because the earlier ZIP was unavailable.

## Target environment
- Minecraft Java 26.3
- Java 25
- Fabric Loader 0.19.0+
- Fabric API 0.166.2+26.3

## Build
Run with Java 25 and a compatible Gradle installation:

```powershell
gradle build
```

The remapped mod JAR should be in `build/libs/`.

## Current implementation status
- Fabric main/client entrypoints and a Right Shift screen shell: present.
- OP-gated server command root (`/easyprefix`, permission level 2): present.
- Prefix and group command handlers: initial implementation; data is written to a world JSON file.
- Direct teleport and spectator teleport commands: initial implementation.
- Persistent-data loading on server start: not yet implemented.
- Server-to-client GUI data synchronization and server-side request payloads: not yet implemented.
- Robust nameplate + player-list/team prefix integration: not yet implemented. Current nameplate code applies a custom display name and needs in-game validation.
- GUI controls are currently a shell, not wired to admin actions.

**This is not a release build.** The project has not been compiled or tested against the 26.3 game runtime in this environment. Treat the source as a development starting point until CI compilation and an in-game test pass.
