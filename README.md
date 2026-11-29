# EasyPrefix — Minecraft 26.3 / Fabric

EasyPrefix is a development build for Minecraft Java 26.3 using Fabric and Java 25.

## Build

The GitHub Actions workflow in `.github/workflows/build.yml` builds the project with Gradle 9.8.0 and uploads a JAR only when the build succeeds.

## Implemented source

- Server entrypoint and OP-level-2 command gate.
- Commands for setting a player's prefix, assigning a group label, and teleporting to an online player.
- Per-world JSON persistence for prefix and group assignments.
- Client Right Shift keybind and an initial admin screen with command-backed controls.

## Not implemented or not yet verified

- Full online-player list and group create/edit/delete management in the GUI.
- Prefix integration with the vanilla player list (TAB).
- Verified nameplate rendering for all clients.
- Spectator/invisible teleport mode.
- In-game multiplayer and dedicated-server testing.

The project is not considered release-ready until GitHub Actions completes successfully and the resulting JAR is tested in Minecraft 26.3 with Fabric.
