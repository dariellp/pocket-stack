# Testing and evidence

Use the [build guide](BUILDING.md) and a disposable desktop environment. Drivers modify inventory, settings and worlds and exit the client. Never install them in a play profile. Run only the modes affected during development. Before a stable release test all supported combinations. Keep logs and unredacted screenshots out of Git.

## Automated paths

After a matching test build, choose the smallest applicable command from the root. These alternatives launch Minecraft.

```powershell
# Fabric 26.3 Survival
./check-gameplay.ps1
# Deep Freeze after building test fixtures for each loader and game
./check-gameplay.ps1 -Game 26.4.1,26.4 -Loader fabric,forge,neoforge -Mode survival,creative -Install264 $install
# Target a pair of modes
./check-gameplay.ps1 -Game 26.3 -Loader fabric -Mode survival,creative
# Three separate launches, A then B then A in one disposable directory
./versions/26.3/port/run.ps1 -Loader fabric -Mode persistence
# Full local matrix after a full test build. Add the same 1.21.1 Forge override used for the build, if needed.
./check-gameplay.ps1 -Game 26.3,1.21.11,1.21.1,1.20.1 -Loader fabric,forge,neoforge -Mode survival,creative
```

[check-gameplay.ps1](../check-gameplay.ps1) records per-case results in ignored `work/qa-*/results.csv`. Inspect failures in the run directory and confirm the driver reached its final checks. Local drivers exercise game input, inventory moves and integrated server counts. Coverage varies by port. The [26.3 runner](../versions/26.3/port/run.ps1) accepts `-GuiScale 2` or `3` and optional `-ModMenuJar` and `-FabricApiJar`. Inspect screenshots for button visibility and matching click targets. The automated 26.3 client starts muted. Use [manual checks](PLAYTEST.md) for audibility, physical Alt, slight drags, responsiveness, configuration migration and actual mod combinations.

## Dedicated paths

Only run on a trusted machine with authorization for a disposable server and acceptance of the [Minecraft EULA](https://www.minecraft.net/en-us/eula). The explicit `-AcceptEula` writes acceptance there. Use the matching official server JAR with the manifest hash check. Keep listeners on 127.0.0.1, randomized allowlisted non-operators, administration off, and firewall and router unchanged. Local offline fixtures lack identity authentication. Confirm process shutdown and a closed port even on failure.

```powershell
./check-gameplay.ps1 -Game 26.3 -Loader fabric -Mode shared -DelayMs 300 -ServerJar ./work/guest26-server.jar -AcceptEula
# Run one exact game version per invocation. The two protocols differ.
./check-gameplay.ps1 -Game 26.4.1 -Loader fabric,forge,neoforge -Mode shared -Install264 $install -ServerJar ./work/server-26.4.1.jar -AcceptEula
./check-gameplay.ps1 -Game 26.4 -Loader fabric,forge,neoforge -Mode shared -Install264 $install -ServerJar ./work/server-26.4.jar -AcceptEula
```

- **Shared** on 26.3, 26.4 and 26.4.1 runs two clients and a delayed inbound path (100–500 ms setting). Check actual overlap, final chest and player counts, drops and shutdown in `checks.log`. Include Forge and NeoForge before release. Delay alone cannot model packet loss.
- **Single guest** on 26.3 uses [guest.ps1](../versions/26.3/port/guest.ps1) without `-Shared`. It checks a different set of checkpoints. The older example below describes that scenario.
- **Legacy guests** use the [multiplayer harness](../versions/multiplayer/README.md) for 1.21.11 and 1.20.1. The separate 1.21.1 adaptation was found in private test files. It still needs review and validation before inclusion. See [recovery status](DEVELOPMENT_STATUS.md#open-risks-and-suggested-priorities). The root runner's local modes cannot stand in for it.

## Recording a result

Record version or commit, actual JAR or production-class comparison, game, loader, Java, mode, fixture, counts, failures and retries. State whether a check was executed, reviewed from existing evidence or unavailable. A combined test JAR can differ from the shipped JAR. Validate release packaging separately. Keep a short versioned summary here and move long investigations to historical notes.

Useful future automation includes malformed and foreign configuration cases, item conservation under correction and cancellation, a reproducible 1.21.1 guest and visible-button versus click-target checks at narrow scales. These are proposals.

## 1.3.1-beta.1 compatibility checks · 29 December 2026

The primary Windows checkout used Java 25.0.5.1, Fabric Loader 0.20.1 and the [pinned Forge and NeoForge clients](../versions/26.4/port/loaders/README.md). The first 26.4.1 Creative runs on all loaders targeted incorrect slots. The first Fabric shared run also stopped at Creative collection. The 26.4 picker starts with armor and omits five crafting slots. Corrected the simulated clicks and Q key targets without changing the expected inventory results.

The local drivers exercise stack matching, overflow, exclusions, favorites, transfers and drop protection. Fabric 26.4.1 screenshots showed aligned gold markers and Stack buttons in both modes. The dedicated fixture uses two allowlisted non-operators, a 300 ms inbound delay and a separate vanilla server on loopback. It checks chest totals of 73, 80 and 83 before both players deposit into a shared double chest. The shared target is 120 + 13 + 17 = 150 stone with five marked and four offhand per player and zero drops.

All 12 local and six shared cases reached PASS ALL. Production class bytes in each successful client matched the corresponding icon-free JAR. Both clients completed each shared case, the server confirmed the counts and the listener closed. The table records the final seven characters of each private run directory under `versions/26.4/port/runs`.

| Game | Loader | Survival | Creative | Shared | Overlap | Observed delay (ms) |
| --- | --- | --- | --- | --- | --- | --- |
| 26.4.1 | Fabric 0.20.1 | a8e2e88 | b3ba7a8 | 4b919ff | 699 ms | 300 / 302 |
| 26.4.1 | Forge 68.0.4 | cbbfc8b | 9c650dc | 438988e | 808 ms | 300 / 300 |
| 26.4.1 | NeoForge 26.4.1.7-beta | 69480d8 | cc2565b | 447d905 | 628 ms | 300 / 301 |
| 26.4 | Fabric 0.20.1 | f38605b | 4f5f6a2 | 490dafd | 738 ms | 301 / 300 |
| 26.4 | Forge 67.0.8 | 4eb65f0 | cf0535a | 4c3d975 | 728 ms | 300 / 300 |
| 26.4 | NeoForge 26.4.0.34-beta | 59d5af0 | 894009a | 4e54b3c | 724 ms | 301 / 300 |

**Open observation on Forge 26.4.** Run `4e7ba0b` passed the three individual server count checks but the peer failed the offhand and inventory marking assertion before the shared transfer. The saved marks contained only backpack slot 10. The unchanged retry passed. The cause is unknown. Recheck first-time offhand marking after connecting before promoting this build.

Package validation covered all six regular builds and their icon-free copies. A clean source copy rebuilt with the same dependencies produced identical archive entry contents. This does not verify a fresh machine. Outstanding manual checks include physical input, audible feedback, Mod Menu, third-party inventory mods and real servers.

## 1.3.1 offhand investigation and release verification

Added a test-only check for the first Alt-click and 20 unmark/remark cycles on each client, verifying the four offhand items and empty cursor after every click. Three new Forge 67.0.8 shared runs on 26.4 passed (QA folders 6a4d09b6, 5c47b150, 9181e522). All 246 toggles passed. All three servers verified 150 stone, protected items and zero drops, then closed their listeners. The isolated miss was not reproduced. No runtime workaround was added. If it recurs, the assertion now reports hover, active screen, slot contents and cursor state.

The six icon-free 1.3.1 JARs matched the tested beta entry by entry after accounting for the version string in loader metadata. The final Fabric 26.4.1 distribution also passed a disposable Survival run. See [SHA-256 hashes](../publishing/1.3.1/SHA256SUMS.txt).

## 1.3.0 release checks · 26–27 December 2026

All 12 game and loader combinations below passed both Survival and Creative in separate disposable worlds. The 24 final runs are recorded locally under `work/qa-36eed4a2`. See the [release worksheet](../publishing/1.3.0/README.md) for commands and the [distribution checksums](../publishing/1.3.0/SHA256SUMS.txt) for the 11 client JARs. Minecraft 1.20.1 shares the Forge binary with NeoForge 47.1.106.

- **26.3 dedicated** — Fabric, Forge and NeoForge each passed a two-client run (`work/qa-5775c1f1`). The tests confirmed a transfer of seven stone at the edge of Survival reach. For simultaneous deposits, each pair of players had 300–301 ms of simulated inbound delay, with 692–695 ms of overlapping access. Each shared chest went from 120 to 150 stone. Both players kept five marked items and four offhand items. No drops were recorded.
- **1.21.11, 1.21.1 and 1.20.1 dedicated** — All nine single-client combinations completed Survival and Creative on disposable vanilla servers. Each recorded 73, 80 and 83 stone at successive checkpoints, five marked items retained, 64 gravel in the barrel, no change to distant or empty storage and zero dropped items. The 1.21.1 runs used a local adaptation of the earlier test driver. Every dedicated server, including failed attempts, stopped and its port was checked closed.
- **1.20.1 login caveat** — The first Forge and two NeoForge attempts disconnected about 30 seconds after the server logged a join, before the client reached gameplay on JDK 21.0.1. Forge passed a separate retry with unchanged settings. NeoForge passed with Minecraft's bundled Java 21.0.7 client. Kept compression at 256. Similar timeouts occurred during 1.2.0 testing. These results do not establish the cause or guarantee the newer runtime fixes it. Java 17 is the bytecode target, not a tested runtime for this release.
- **Packaging** — All 11 normal builds and all 11 icon-free distribution files passed validation. Compared the production classes in the Forge and NeoForge multiplayer fixtures byte for byte with the distribution files. Fabric used a separate driver. The upload set omits the temporary logo and associated metadata. The packager verifies all other file contents against the local builds.
- **Scope** — Local vanilla servers bound only to loopback with allowlisted non-operators, remote management disabled and test worlds separate from player saves. A simulated inbound delay is not a packet-loss test. Third-party protections, custom menus, other mods and real network conditions may affect results. Scripted input does not test every human click or swap timing.

## Historical 1.2.0 test results

| Minecraft | Loader | Local Survival | Local Creative | Dedicated multiplayer |
| --- | --- | ---: | ---: | ---: |
| 26.3 | Fabric 0.20.1 | 35/35 | 29/29 | 17/17 |
| 26.3 | Forge 66.1.13 | 35/35 | 29/29 | 17/17 |
| 26.3 | NeoForge 26.3.0.119 | 35/35 | 29/29 | 17/17 |
| 1.21.11 | Fabric 0.19.5 | 35/35 | 29/29 | 17/17 |
| 1.21.11 | Forge 61.2.6 | 35/35 | 29/29 | 17/17 |
| 1.21.11 | NeoForge 21.11.48 | 35/35 | 29/29 | 17/17 |
| 1.21.1 | Fabric 0.19.5, Forge 52.1.0, NeoForge 21.1.251 | 35/35 each | 29/29 each | 17/17 each |
| 1.20.1 | Fabric 0.19.5, Forge 47.4.32 | 35/35 each | 29/29 each | 17/17 each |
| 1.20.1 | NeoForge 47.1.106 | 35/35 | 29/29 | 17/17 |

One NeoForge 1.21.11 client shut down during world loading and triggered its shutdown watchdog. A new Survival run passed and saved normally. Counts use the final successful run per combination. Tests simulate Minecraft inputs and check both the client and the integrated server. They do not cover OS-level key interception, modded containers, all modpacks, public servers or concurrent players. See [development notes](DEVELOPMENT.md) for issues uncovered during testing.

### Multiplayer follow-up for 1.21.11 and 1.20.1

All six combinations completed the 17 client checks and the same three server checkpoints shown below for 26.3, with the standard compression threshold of 256. Each used a fresh local vanilla dedicated server and one non-operator client on Java 21. Fabric loaded the distributed JAR alongside the test driver. For Forge and NeoForge the fixture contained the mod and test hooks together. Every production class matched the distributed JAR byte for byte. The [six-run record](multiplayer-results.txt) contains the individual checks.

Two earlier attempts on 1.20.1 timed out during login before any gameplay assertions ran, one each on Forge and NeoForge. The server recorded the player joining and disconnecting after 30 seconds. Forge also passed with network compression disabled. NeoForge timed out with it disabled and passed at the standard setting. The cause remains unresolved. No production code changed.

The tests used loopback only, a one-player allowlist, no operators, disabled command blocks and no remote administration. The harness verified a single local listener and checked each port after shutdown. All nine temporary server directories and both server downloads were removed. No firewall, router or personal save changes were needed. These runs do not establish reliability on public servers, over high latency or with simultaneous players.

See [the older-version fixture](../versions/multiplayer/) for setup and verification.

### Historical single-guest 26.3 procedure

Only on a machine where you agree to the [Minecraft EULA](https://www.minecraft.net/en-us/eula). Read the scripts before use. The explicit `-AcceptEula` switch writes acceptance inside the disposable server directory. Use only Mojang's official 26.3 server JAR matching the version manifest. The harness checks its SHA-1 before launch.

1. Build the selected loader with `-Tests` using the local paths described in the [26.3 README](../versions/26.3/port/README.md). The launcher expects the Fabric profile and Java 25 runtime there.
2. From that folder run `./guest.ps1 -Loader fabric -Jar <absolute-path-to-official-server.jar> -AcceptEula`. Repeat separately with forge and neoforge.
3. Check the generated `runs/guest-*/checks.log` for three verified counts, PASS ALL and closed port. Confirm the client log records 17 checks. Inspect the server log if a checkpoint fails. Remove only that temporary run's server folder after it has stopped.

The harness is for offline fixtures on this PC only. It uses a randomized, allowlisted, non-operator player. Offline mode does not authenticate identities, so never expose it to a network. Binding to 127.0.0.1 limits network access to this computer. Other local processes are still part of the trust boundary. No firewall or router changes are needed. The process is stopped in a finally block, with a timeout fallback.

### Historical 1.2.0 single-guest checkpoints for 26.3

All three releases matched the production classes loaded by the three clients. Each server recorded one join. The test ran Survival then Creative. Initial storage held 60 stone and 60 gravel. The distant chest held 8 dirt.

| Checkpoint | Near chest | Barrel | Held stack | Other favorite |
| --- | ---: | ---: | ---: | --- |
| Survival inventory button | 73 stone | 64 gravel | 7 unmarked | 5 in backpack |
| K with hotbar enabled | 80 stone | 64 gravel | Empty | 5 in backpack |
| Creative inventory button | 83 stone | 64 gravel | 4 marked | 5 moved into second hotbar slot |

At each checkpoint the server confirmed six dirt remained with the player, eight stayed in the distant chest, the empty chest remained empty and zero dropped items existed. The Creative test also confirmed the previous favorite slot was empty.

In the completed tests the only game listener was on loopback. Status, management, JMX, query, RCON and command blocks were disabled. Each server stopped, its port refused connections and the temporary server directories and downloaded server JAR were removed.
