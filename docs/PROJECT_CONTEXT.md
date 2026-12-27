# Pocket Stack

Pocket Stack by dariellp is a standalone Minecraft Java client mod. The goal is to return from a trip, put matching supplies away without stopping to open inventory, and keep chosen stacks safe while moving them naturally. Survival and Creative both matter. Changes should feel immediate, follow vanilla inventory rules and avoid accidental transfers or drops.

**Start here** — Check the current branch, worktree and local changes before editing. The 1.3.0 worktree is named `pocket-13` on `development/1.3.0`. See [current status](DEVELOPMENT_STATUS.md), [decisions](DECISIONS.md), [testing](TESTING.md) and [release guide](RELEASING.md). Earlier development history covers 1.2.0.

## Repository map

| Java Edition | Source under versions/ | Environment used |
| --- | --- | --- |
| 26.3 | 26.3/port shares gameplay across Fabric, Forge, NeoForge | Java 25 runtime. Forge classes target 21 |
| 1.21.11 | 1.21.11/v12111 for Fabric, 1.21.11/fml for Forge and NeoForge | JDK 21 |
| 1.21.1 | 1.21.1/fabric, forge and neoforge each have their own port | JDK 21 |
| 1.20.1 | 1.20.1/v120 for Fabric, forge120 serves Forge and early NeoForge, neo120 contains test helpers | Java 17 target, tested with JDK 21 |

Use the [version naming guide](RELEASING.md#version-naming) for all new test builds and public releases.

The eight source sets produce 11 JARs for 12 combinations. Keep behavior aligned across copies. Minecraft mappings, rendering, key input and mixin descriptors differ. Each port has `src/pocket`, loader resources and a PowerShell build. Check extra loader subdirectories for metadata. The `test`, `creative`, `creative-test` and `versions/multiplayer` trees contain disposable drivers. `publishing/` holds branding, validation and historical release material. Private caches, test worlds and packaged files live under ignored work, runs, build and outputs directories. Never commit those directories.

The optional Fabric Mod Menu adapter is shared under `versions/modmenu`. The two compile-only declarations mirror the method signatures used from the installed API. Java compiles the adapter against each port's named Screen with `-implicit:none`. Never package these declarations. Mod Menu supplies its own API at runtime. Keep this folder with the port sources for builds. The packaging check enforces adapter presence only for Fabric, optional dependency status and API exclusion.

Release notes live in `publishing/1.3.0/`. The files directly under `publishing/` describe stable 1.2.0. Use the [worksheet](../publishing/1.3.0/README.md) for the version-specific upload CSV and checksums. No upload command runs during packaging.

## Gameplay and code paths

- **Pocket.java** owns key mappings, connection changes, favorite state, the eligible inventory snapshot and the stack request. K runs during gameplay. The inventory Stack button also works on Creative's player inventory tab. F8 opens OptionsPage. Hotbar stacking defaults off. The nine hotbar and 27 backpack slots are eligible, subject to settings. Armor, the cursor and the offhand are never quick-stacked.
- **Actions.java and mixins** intercept Alt + left-click on player slots, including the offhand. The offhand has inventory index 40 and player-menu slot 45. Creative uses wrapper slots and its own click path. Full moves carry the marker. Shift-click moves a favorite only between backpack and hotbar in the player inventory, including the Creative inventory tab. See the empty-slot rule in [decisions](DECISIONS.md). Right-click splitting leaves the original marked. Placing single items keeps the marker on the cursor until the last item moves. An exhausted drag chooses one largest receiving portion, preferring the origin on ties. Gameplay F observes the server-applied swap. Q, Ctrl+Q, outside drops and Creative trash have guards. This is soft protection. It cannot prevent death, consumption, commands or arbitrary inventory changes by other mods.
- **Deposit.java** runs on the integrated server thread. Single-player scans loaded storage within 2–24 blocks, default 12. It checks the snapshot again, skips inaccessible storage, combines double chests and prefers partial matches across containers before overflow. Empty storage stays empty. Match item and components or legacy tags, including custom names.
- **Remote.java** runs on the client on dedicated servers. It closes the inventory, checks visible ordinary chests and barrels within server reach and opens one at a time through vanilla interactions. It waits for menu synchronization, checks menu identity and slots, then issues up to four quick moves per tick. Center hits have a crosshair and nearest-outline fallback, checked against the first block hit and normal player reach. The scan distinguishes checked destinations from out-of-range ones. Manual input takes priority. Pending transfers wait briefly for inventory corrections before counting. See [decisions](DECISIONS.md). Counts sent are predictions. The server can reject or correct them. No custom server component, reach extension or bypass of server rules. Custom menus, named containers and protected areas can interrupt a scan.
- **Double-click collection** stays vanilla unless another visible player stack matches the cursor and is favorited. In that case Actions.collectLoose combines only ordinary matching player stacks using the vacated player slot and standard pickup actions, then returns the result to the cursor. Partial stacks go first and overflow stays in its donor slot. The filtered action never pulls from storage. Creative uses the real player menu behind its inventory wrappers.
- **Feedback.java** accumulates per-operation item counts, unique receiving positions, chest/barrel types and matched leftovers. The integrated server hands a result to the client without exposing live containers. Remote uses predicted deltas and tracks full slots until the last eligible destination. Only display the final count once. Feedback is local to the player.
- **OptionsPage.java** groups F8 into Stacking, Feedback and Button. The notification modes are Detailed, Minimal and Off. Off suppresses text, sound and highlights. The existing feedback flag preserves older opt-outs. Other defaults are detailed results, sound and highlights on, and a labeled button. The button can also be icon-only. The Survival position preview, hit test and rendering use the same layout functions in Actions. Creative limits placement to the free space above the grid.
- **Exclusions.tick** runs through Feedback.tick on the client. It checks the targeted block only, caches an excluded target for the Hotbar crosshair mixin and traces a single combined outline for paired chests over 60 visible ticks. No global scan. The latest toggle replaces any previous animation. Sound volume defaults to 55% and the new Outlines and Aim icon options default on. Keep the existing aimLabel key for settings compatibility. Rendering rechecks the live hit and never writes to the action bar. The injection is optional so an incompatible HUD override cannot block startup. F8 preview uses the same chime helper as a successful deposit.
- **Prefs.java** stores toggles, button offsets, range, markers and exclusions in the client profile's `config/dariellp-pocket-stack.json`. If absent, recognizable legacy `config/pocketstack.json` settings can be read. Writes target the new file only. Marks use a world or server plus player key, slot and item ID. They do not modify stack data. The mod avoids unchanged marker writes, debounces changes, serializes a snapshot on the client and sends file writes to an ordered worker. Closing drains pending writes.
- **Exclusions.java** scopes locations by the same profile key plus dimension and position. Aim at a chest or barrel before F8, then click Exclude storage or Include storage. Either half selects both positions. Replacing a block there retains the exclusion. The integrated server reads an immutable snapshot.

## Building and testing

Use PowerShell 7, Python 3.11+ with tomllib, JDK 21, the CurseForge Minecraft installation and its Java 25 epsilon runtime. Each port README describes the local manifests, mappings, assets and loader caches. These commands assume prepared dependencies. On this PC use the bundled Python if the Windows python alias does not work.

~~~powershell
$py = "$env:USERPROFILE/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe"
# Validate existing builds and package local copies into this worktree's outputs.
./build-release.ps1 -PackageOnly -Python $py
# Full build with test fixtures only when needed. Separate Forge runtime on this PC.
./build-release.ps1 -Tests -Python $py -Forge1211Install ../forge-runtime
# Targeted local example. These launch disposable clients.
./versions/26.3/port/build.ps1 -Loader fabric -Tests
./versions/26.3/port/run.ps1 -Loader fabric -Mode survival
./versions/26.3/port/run.ps1 -Loader fabric -Mode creative
# Three separate starts in one disposable directory, A then B then A
./versions/26.3/port/run.ps1 -Loader fabric -Mode persistence
~~~

After the test build, the PowerShell 7 runner creates disposable worlds and records each case in ignored `work/qa-*/results.csv`. The default runs one Fabric 26.3 Survival test. Narrow the selection to avoid unnecessary reruns. Each 1.21.1 build now produces both drivers without swapping source files. The 1.20.1 NeoForge test runtime lives under `work/neo120`.

~~~powershell
./check-gameplay.ps1
./check-gameplay.ps1 -Game 26.3,1.21.11,1.21.1,1.20.1 -Loader fabric,forge,neoforge -Mode survival,creative -Forge1211Install ../forge-runtime
~~~

For a dedicated 26.3 Fabric check, use a matching hash-verified official server JAR and existing EULA authorization for disposable local tests only. Run from the development root with the JAR path supplied explicitly.

~~~powershell
./check-gameplay.ps1 -Game 26.3 -Loader fabric -Mode shared -DelayMs 300 -ServerJar ./work/guest26-server.jar -AcceptEula
~~~

The shared fixture uses two random allowlisted non-operators and delays inbound packets after login. Keep listeners strictly on 127.0.0.1, remote administration off and firewall/router unchanged. Verify shutdown, closed ports and server counts in checks.log. Remove only confirmed disposable server artifacts after shutdown. Never put test JARs into a play profile. See [legacy multiplayer harness](../versions/multiplayer/README.md) for other targets. Package checks cannot validate runtime mixin targets or gameplay. Record which binaries actually ran.

[GitHub](https://github.com/dariellp/pocket-stack) · [Issues](https://github.com/dariellp/pocket-stack/issues) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/pocket-stack) · [Modrinth](https://modrinth.com/mod/pocket-stack)
