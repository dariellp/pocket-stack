# Pocket Stack

Pocket Stack by dariellp is a client mod for Minecraft Java Edition. Return from a trip, press **K** as you walk through storage and keep the tools and supplies you care about. **Alt + left-click** marks an individual stack. Ordinary moves should feel like Minecraft. **F8** gives the player control over what moves and how much feedback they see.

## Product direction

Terraria inspired quick stacking and favorites. A gameplay shortcut solves the interruption of opening the inventory while leaving Minecraft's movement rules intact. Stack to Nearby Chests 0.5.10 was an early reference. The standalone implementation requires neither that mod nor an add-on on the server. See the [origin and early fixes](DEVELOPMENT.md).

Keep clicks responsive, messages plain, cues subtle and the inventory usable at different GUI scales. Favor predictable transfers, recovery from mistakes and respect for server permissions over raw speed. A favorite can move with a stack and vary by world. Empty storage stays empty. These choices differentiate Pocket Stack from slot locks and server-assisted deposit systems. See [prior comparison](DEVELOPMENT_STATUS.md#comparison-already-performed).

Fabric 26.3 is the owner's usual first playtest target. Keep Survival, Creative, single-player and multiplayer in scope across the matrix. A successful Fabric test says little about a different loader's input, rendering or server sync.

## Repository map

| Java Edition | Source under versions/ | Environment used |
| --- | --- | --- |
| 26.4 and 26.4.1 | 26.4/port shares gameplay across both patches and all three loaders | Java 25 runtime. Forge classes target 21 |
| 26.3 | 26.3/port shares gameplay across Fabric, Forge, NeoForge | Java 25 runtime. Forge classes target 21 |
| 1.21.11 | 1.21.11/v12111 for Fabric, 1.21.11/fml for Forge and NeoForge | JDK 21 |
| 1.21.1 | 1.21.1/fabric, forge and neoforge each have their own port | JDK 21 |
| 1.20.1 | 1.20.1/v120 for Fabric, forge120 serves Forge and early NeoForge, neo120 contains test helpers | Java 17 target, tested with JDK 21 |

Use the [version naming guide](RELEASING.md#version-naming) for all new test builds and public releases.

The 1.3.0 release uses eight source sets for 11 JARs and 12 combinations. The separate Deep Freeze adds one source set and six JARs. Keep behavior aligned across copies. Minecraft mappings, rendering, key input and mixin descriptors differ. Each port has `src/pocket`, loader resources and a PowerShell build. Check extra loader subdirectories for metadata. The `test`, `creative`, `creative-test` and `versions/multiplayer` trees contain disposable drivers. `publishing/` holds branding, validation and historical release material. Private caches, test worlds and packaged files live under ignored work, runs, build and outputs directories. Never commit those directories.

Shared tools include [Fabric Mod Menu integration](../versions/modmenu/), [build orchestration](../build-release.ps1), [gameplay runner](../check-gameplay.ps1) and [packaging](../publishing/). The top-level historical publishing texts cover 1.2.0. Later releases have versioned subdirectories.

## Working from the primary checkout

Open the repository root that contains `AGENTS.md`, `build-release.ps1` and `versions/`. Start a new session there. The documentation and tracked tools travel with the repository. Existing local caches, archived test runs and design files do not.

Keep `main` ready for stable source and reviewed documentation. For a new update, normally use one short-lived branch such as `development/<target>` in this same folder. Reserve extra worktrees for simultaneous porting, isolated comparisons or release maintenance. Check the current branch and local edits before starting. Never assume a legacy branch is the latest release just because its name contains a version.

Checkpoint coherent, tested changes with owner authorization. Push reviewed work to GitHub for recovery, remembering that development branches there are public. Keep private materials in a separate verified backup. Tag the exact stable source as described in [releasing](RELEASING.md).

## Where to continue

Start with [current status](DEVELOPMENT_STATUS.md). The [working agreement](../AGENTS.md) routes specific tasks. Use [features](FEATURES.md) for player expectations, [architecture](ARCHITECTURE.md) for implementation and [decisions](DECISIONS.md) for trade-offs. Keep the current snapshot short. Update the guide covering a changed behavior or command at the same milestone. Preserve old test results with their original version and scope.

## Project identity

[GitHub](https://github.com/dariellp/pocket-stack) · [Issues](https://github.com/dariellp/pocket-stack/issues) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/pocket-stack) · [Modrinth](https://modrinth.com/mod/pocket-stack) · [All rights reserved](../LICENSE.md)

The owner directs and playtests the project. AI assisted extensively with code, tools and text. No AI runs in the game. Keep disclosure and the unlisted Modrinth visibility intact. Check [release guidance](RELEASING.md) before changing public assets.
