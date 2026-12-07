# LowTide Client

An original, lightweight PvP client for **Minecraft 26.3** on **Fabric** (Java 25, Gradle 9.6.0).

> **Status: Phase 1 (foundation).** The build system, module framework, event bus, settings and config
> saving are in place. No gameplay modules, ClickGUI or HUD exist yet. They arrive in later phases.
> The jar from this phase loads, but does nothing visible in game.

## Versions used

| Component | Version |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.0+26.3 |
| Fabric Loom | 1.19-SNAPSHOT (`net.fabricmc.fabric-loom`, no remapping) |
| Gradle | 9.6.0 (wrapper) |
| Java | 25 |

All of these live in `gradle.properties` and the wrapper properties.

## Build it on GitHub (no local setup needed)

1. Create a new GitHub repository.
2. Upload **all** project files, including the hidden `.github` folder, `gradlew`, and `gradle/wrapper/gradle-wrapper.jar`.
   Easiest: install Git and run `git init`, `git add .`, `git commit`, then push. Dragging files into the web uploader also works, but make sure `.github/workflows/build.yml` and `gradle/wrapper/` show up in the file list.
3. Open the **Actions** tab (enable workflows if GitHub asks).
4. Select **LowTide Client Build** in the left sidebar.
5. Click **Run workflow**, then **Run workflow** again.
6. Wait for the run to finish (a first run can take a few minutes).
7. Open the successful run.
8. Scroll to **Artifacts** at the bottom of the run page.
9. Download **LowTide-Client-26.3-Fabric**.
10. Extract the ZIP to get the `.jar`. Put it in `.minecraft/mods` together with Fabric API 0.169.0+26.3.

To build a new version after changing the source, push your changes and repeat steps 3 to 10.
If the run fails, open the failed step's log and send it to me so I can fix it.

## Installing

Requires Fabric Loader 0.20.1 or newer for Minecraft 26.3, Fabric API, and Java 25
(the official launcher provides Java 25 for 26.x).

## Implemented in Phase 1

- Event bus (`EventBus`, `Event`, `TickEvent`) with per-listener crash isolation
- Module framework (`Module`, `ModuleManager`, categories, search, keybind value, listeners attached only while enabled)
- Settings: boolean, number (clamped and stepped), mode, color, keybind
- Config saving and loading (`config/lowtide/config.json`): atomic writes, corrupt files moved aside, wrong-typed values ignored
- Unit tests for all of the above (run automatically by the workflow)

## Planned phases

1. Foundation (this phase)
2. Combat and ESP modules
3. ClickGUI, HUD, animations
4. Movement modules, performance options (low-performance mode)

## Known limitations

- Phase 1 was written without access to Fabric's Maven repository, so the Minecraft-dependent part
  (`LowTideClient.java`, the Loom setup) has **not been compiled yet**. Its first real compile happens on GitHub.
- The framework classes were compiled and unit-tested outside Minecraft on JDK 21. The workflow runs them again on Java 25.
- Nothing has been run inside the game yet.
