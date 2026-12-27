# Development status · Pocket Stack 1.3.0

The owner playtested beta.8 on Fabric 26.3 and requested a slightly smaller exclusion icon. The final build reduces the icon from 13 × 9 to 11 × 8 GUI pixels in all eight source sets and preserves the red minus, volume and particle settings. Beta.7 remains disabled in the test copy. No release build is installed there.

All 24 local and 12 dedicated combinations completed successfully, including delayed shared-chest tests on all three 26.3 loaders. Two 1.20.1 loaders required login retries. The cause is unresolved. See [release validation](TESTING.md), [changes](../publishing/1.3.0/changelog.md) and [release checklist](../publishing/1.3.0/README.md). The following beta notes record observations at each milestone. Older installation and test status entries are historical.

## Git and recovery

The 1.3.0 development worktree is on `development/1.3.0`, based on `bf35260`. The approved 1.2.0 source is tagged `v1.2.0` at `57c8b18`. Preserve the historical 1.2.0 checksums under publishing/. Keep private caches, worlds, generated archives and raw logs out of Git.

## What changed

- **Favorites13** implemented slot 40 support, marker drawing, offhand drop guards, swap tracking, split and placement rules and player-slot drag handling. It also removed unchanged marker writes. The planned Mod Menu screenshot was interrupted before verification.
- **Storage13** implemented clearer outcomes, paired-chest checks, manual cancellation, rate-limited transfers, validation of menu identity and source stacks, plus the dedicated two-client fixture. The completed handoff run is recorded below.
- **Packaging13** updated metadata across loaders, integrated the existing temporary icon, built the ports and added automated package checks. Website, issue tracker, source, author, description, licensing and the Fabric Mod Menu link are present in the appropriate manifests.
- **Integration** added profile and dimension scoped exclusions in F8, legacy settings recognition, ordered background writes, combined blocked/excluded feedback and regression tests. Handoff review added an explicit Forge 1.21.1 runtime override to the build driver and stricter rejection of test classes in release JARs.

## Beta.8 • quieter exclusion feedback

The owner tested beta.7 in the Fabric 26.3 test copy (beta.6 disabled). Keep the quiet chime, volume controls and red/green particles. Beta.8 is local only. No profiles were changed for beta.8.

All eight source sets now show a small chest with a red minus beside the first-person crosshair while targeting excluded storage. The previous action-bar reminder is gone. F8 → Feedback → Aim icon keeps the old preference. Transfer messages are unchanged.

**Evidence.** Minecraft 26.3 single-player Survival passed on Fabric (83 checks with Mod Menu at GUI scale 3, run 48c326f), Forge and NeoForge (work/qa-69d6696f). Screenshots from all three show the icon. Tests cover persistence past particle fade, looking away, restoring the chest, rapid toggles and disabling the icon. All 11 normal and 11 no-icon packages validated. The offline publishing preview passed. All 88 normal beta.1–8 checksums matched. Find the builds and screenshots in the sibling outputs/Pocket-Stack-1.3.0-beta.8 folder. Beta.8 still needs live multiplayer, Creative and older-version gameplay checks.

## Beta.7 • storage indicators and release rehearsal

**At the time of the beta.7 build.** The Fabric 26.3 test copy had beta.6 installed and verified with beta.5 disabled. The original profile retains 1.2.0. Beta.7 is local only. No approval to install it, commit, push or submit a release has been assumed. The work remains uncommitted in development/1.3.0.

**Changes across all eight source sets.** Excluding storage traces its perimeter in red dust. Restoring it traces green. A double chest gets one combined perimeter. Only the last switch animates, using 288 particle requests over 60 visible gameplay ticks. Size and density decrease over time. This uses Minecraft's normal particles, so it is not a solid transparency overlay. An action bar reminder appears when aiming at an excluded container. It yields to active feedback and re-arms after looking away. Rapid toggles replace the previous reminder. F8 → Feedback has separate Outlines and Aim label switches. The new vanilla amethyst chime has a 0–100% slider, starts at 55% and shares the same playback path with Play sound. Silent interruption behavior remains unchanged.

**Final evidence.** 11 JARs covering 12 combinations passed package checks. The 11 icon-free copies passed a separate validation, including byte comparisons of production classes and mixin configurations. The rehearsal matched all 11 CSV hashes and refused to label a beta as a stable package. Each beta.1–7 file set matched its recorded SHA-256 hashes.

- Fabric 26.3 Survival with Mod Menu 21.0.3 and Fabric API 0.170.0 at GUI scale 3 passed 79 assertions in `survival-fabric-dfc2d8b`. Includes 50% preview, zero volume, saved settings, success cue, both halves of the outline, fade timing, aim reminder, fast include/exclude changes, recipe button and reach. Sound was muted. The fixture measured requests, not perceived loudness.
- Fabric 26.3 dedicated `guest-fabric-465bbcc` passed ordinary Survival and Creative checkpoints, a real chest at the edge of reach, and two concurrent players with 300 ms inbound delay each. One open each, 674 ms overlapping access, 120 + 13 + 17 = 150 stone, both players retained five marked stone and four offhand items, no drops. Verified both client JARs, loopback isolation and closed port. Removed the server folder. Local evidence remains under versions/26.3/port/runs.
- Forge and NeoForge 26.3 Survival passed in `work/qa-c7f8aeb5`. Fabric 26.3 Creative passed in `work/qa-48812118`. For each of these runs the loaded production classes and mixin configuration matched the delivery build.
- Before the smaller, lighter particle pass and quick-toggle refinement, Fabric 1.20.1 Survival passed in `work/qa-db6153b9`, Forge and NeoForge 26.3 in `work/qa-11d275ee`, and Fabric 26.3 in `survival-fabric-238f818` and `survival-fabric-6224489`. These runs do not imply final beta.7 gameplay coverage for older versions. Final beta.7 dedicated multiplayer coverage is Fabric 26.3 only. No older dedicated servers, third-party server plugins, Forge or NeoForge Creative, or real-user sound check this round.

**Release work.** [Upload worksheet](../publishing/1.3.0/README.md), description, summary, and changelog are separate from the historical 1.2.0 copies. The upload script is local only. Beta files belong in test profiles. Owner review and approval precede a full stable rebuild and final validation. No account settings, visibility, hosted files or user worlds changed.

## Beta.6 • recipe book and server reach

**Owner feedback on beta.5.** Fabric 26.3, multiplayer, GUI scale 3. The owner verified smooth inventory movement, protected Shift and number-key transfers, F swaps, splitting, double-click collection, full and partial storage, multiple destinations, interruption without incorrect counts, all notification modes, sparks and persistent double-chest exclusions after reconnecting. Button styles, placement controls, settings and Mod Menu metadata were acceptable. The quiet pickup cue was hard to distinguish. The recipe book hid a clickable button. “Move closer” appeared in a situation where the owner expected to reach the chests. The exact original server situation remains unverified.

**Changes across eight source sets.** The button moves away from the recipe panel, falls below the inventory when necessary and returns to the saved position. On narrow layouts where the book replaces inventory, disable the button while the book is open. Tooltip is “Quick stack”. Minimal omits secondary hints on ordinary no-match errors and says “Storage full”. Added an optional Mod Menu Configure entry on all four Fabric targets. F8 remains available without Mod Menu. No audio, particle, favorites or interruption behavior changed.

The server scan now tests the current targeted face and nearest outline point if the center-directed ray fails. Each requires a first hit on the same block inside normal reach. A nearby inspected container with no matching contents no longer gets a distance hint just because the scan found other distant containers. Protection plugins, unusual geometry or server rejection can still affect interactions.

**Verification.** All 11 packages passed checks, covering 12 combinations. Compared SHA-256 across beta.1 through beta.6. The 26.3 combined Forge and NeoForge test builds matched production gameplay classes and mixin configuration. No updates installed, published, committed or pushed. The last installed test copy has beta.5.

- Final 26.3 single-client loopback tests passed on Fabric `guest-fabric-4c0e979`, Forge `guest-forge-48c28bc` and NeoForge `guest-neoforge-4dd6916`. Each verified the barrel edge, seven stone into a chest from the edge of Survival reach (near corner ~4.45 blocks, hit toward center ~4.56), reachable storage without a match, an untouched distant sample and no drops. Server checkpoints confirmed 73, 80 and 83 stone. The preliminary Fabric run `guest-fabric-44eaa22` passed the barrel scenario. An intermediate Forge run `guest-forge-47dfbf6` correctly moved six dirt into a second reachable chest the test assumed was unreachable after moving the player. Moved the sample farther away for all three final runs. Kept private logs and verified all listeners closed before removing the temporary server directories.
- Fabric 26.3 Survival at scale 3 with Mod Menu 21.0.3 and Fabric API 0.170.0 passed 68 checks in `survival-fabric-5062caa`. Opened the actual Mod Menu config screen and returned, tested compact button relocation and click, old hitbox rejection, full-width fallback geometry and restored placement. Earlier UI run `survival-fabric-1806bb2` passed before the reach update. Run `survival-fabric-a1f451f` failed one F swap assertion. Added state logging and a ten-tick bounded wait in the test only. The final run passed without logging extra wait on the outward swap. Cause unconfirmed. Monitor F on busy servers.
- Fabric 1.20.1 Survival passed in `work/qa-50dd1624` without Mod Menu. Other older versions have package checks only for beta.6. Older Mod Menu integrations, narrow recipe overlays, full Creative and shared two-client regression coverage and real-server behavior still need validation. Earlier beta.5 evidence is historical.

**Suggested next design.** Consider a brief fading red marker on both excluded halves when toggled, plus “Excluded from quick stack” on aim so old exclusions remain discoverable. Avoid constant visual clutter. Consider a distinct soft success cue with preview or volume control. Await owner feedback before developing these.

## Beta.5 • multiplayer reliability and test coverage

All eight source sets now hold each destination's predicted count briefly while checking the affected inventory slots. A benign refresh of a shared chest can continue. A changed source stops the scan and skips success cues. Cancellation during an outstanding open blocks an immediate retry until a reply or timeout. Empty or changed inventories avoid additional opens. See [trade-offs](DECISIONS.md). The normal click path does not wait for this check.

### Dedicated vanilla 26.3

Each run used two concurrent non-operators on a new, allowlisted, loopback-only server. The test delayed incoming play packets only for the final shared deposit. Both players opened the same double chest once. Server checks confirmed **120 + 13 + 17 = 150 stone**, five protected stone and four offhand items per player, and no dropped items. Independent server checkpoints before latency injection confirmed 73, 80 and 83 stone, 64 gravel, unchanged distant storage and no drops. Also covered full backpack and hotbar, no-merge Shift moves, open chest guard, ordinary double-click, offhand, splitting, exclusions from either half, plus cancellation of a queued transfer before opening. See local `versions/26.3/port/runs/<run>/checks.log` and client and peer logs.

| Loader | Added inbound delay observed for both clients | Overlapping open intervals | Run |
| --- | --- | --- | --- |
| Fabric | 301 / 301 ms | 717 ms | guest-fabric-4630b27 |
| Forge | 100 / 102 ms | 305 ms | guest-forge-42f48df |
| NeoForge | 501 / 501 ms | 1104 ms | guest-neoforge-4e31b60 |

These are observed menu timings, not an FPS benchmark. The delays differed by loader. All three listeners were verified closed and the disposable server folders removed. Test fixtures only use synthetic identities. Production packages contain no delay handler. The earlier shared test setup cleared items and then attempted the preceding torch sequence again. That redundant sequence was removed from the shared stage. JVM flags are now applied after each loader sets its defaults.

### Packaging and local testing

The build with tests and the final package checks passed. All 11 JARs cover 12 targets. 1.20.1 Forge and NeoForge share one file. The 1.20.1 settings classes differed after separate remapping of test drivers. Both drivers were aligned with production before the Forge checks. The final class and mixin comparisons matched across all combined test JARs. Fabric uses separate fixture JARs. The five local beta distributions each matched their own 11 checksums. The delivery folder includes the [playtest checklist](PLAYTEST.md). Beta.5 was installed and hash-verified as the only active Pocket Stack JAR in the Fabric 26.3 test copy. Beta.2 is disabled there. The original profile retains 1.2.0.

### Owner playtest • Fabric 26.3

The owner reported smooth interactions, working favorite transfers by Shift-click and number keys, offhand swaps with F, splitting, double-click collection and a warning when the destination was full. These are owner observations on this profile.

The screenshots show the compact chest button on the left with the recipe book closed. With the book open the icon is absent and a Quick stack tooltip is visible in one screenshot. The 26.3 placement logic checks inventory and screen edges but does not reserve the book area. The owner subsequently confirmed the overlap and hidden click target. See beta.6 above.

### Survival and Creative

All 24 local runs passed. Cells show **Survival / Creative** assertion counts, excluding the terminal PASS ALL. These counts repeat scenarios across loaders. The 26.3 Survival suite includes a simulated source correction after a transfer, verifying the stop message and suppression of success sound and sparks. This injection is local to the fixture. It is not evidence of a real server rejecting a click.

| Game | Fabric | Forge | NeoForge |
| --- | --- | --- | --- |
| 26.3 | 58 / 31 | 58 / 31 | 58 / 31 |
| 1.21.11 | 52 / 31 | 52 / 31 | 52 / 31 |
| 1.21.1 | 52 / 31 | 52 / 31 | 52 / 31 |
| 1.20.1 | 52 / 31 | 52 / 31 | 52 / 31 |

Every loaded Fabric release JAR matched its delivery bytes. For every combined Forge and NeoForge fixture, production classes and the production mixin configuration matched the packaged JAR. See ignored work/qa-8518f122 for Survival, work/qa-d5e1d3b5 and work/qa-789badd7 for Creative, plus work/qa-6e17712c for the NeoForge shared runner. Each results.csv links to logs. The common runner and independent 1.21.1 Creative drivers are documented in [project context](PROJECT_CONTEXT.md). Package and runner improvements were applied incrementally. A clean build from an empty dependency cache was not tested.

The older ports were exercised in solo gameplay. Their beta.5 multiplayer behavior, third-party servers and modpacks, timing under packet loss, same-tick replacement, long sessions and real audio remain unverified. No public server or personal profile was used.

## Beta.4 feedback, Stack button and F8

Detailed results show item and destination counts, with matching leftovers when storage fills. Minimal gives a shorter result. Off disables feedback. Sound and green storage sparks are independently configurable when feedback is on. F8 has separate Stacking, Feedback and Button tabs with screen previews, presets, position sliders and a compact icon. The inventory button snaps away from the Survival grid and stays in a safe area in Creative. See [decisions](DECISIONS.md) for effect limits and multiplayer semantics.

- All 11 packages passed validation and the prior three beta sets still match their versioned checksums. The latest hash list is outputs/SHA256SUMS.txt. The stable public version remains 1.2.0. No installation or publication was performed.
- Fabric 26.3 final solo runs under `versions/26.3/port/runs/` passed 56 Survival checks (`survival-fabric-8baa8b5`) and 31 Creative checks (`creative-fabric-b6b80e0`). Screenshots cover all three settings tabs and both inventory layouts. Verified 13 items across two chests, four stored with 16 matching items left, nine left in a full-only test and 17 across a double chest and two barrels. Test-only instrumentation recorded one sound request and eight particle requests for two destinations. Audio was muted. Volume, subjective appearance and behavior with reduced particles remain for manual review.
- The first test launch failed because the test cue classes were in the wrong Java package. Corrected the fixture. The next Survival run passed before the preview and test refinements. The final runs above used the updated build.
- Dedicated 26.3 runs passed 31 client checks per loader for Survival and Creative. See `guest-fabric-45cf9d6`, `guest-forge-4c87914`, `guest-neoforge-4b44acc`. Verified detailed mixed storage (17 items, two containers) and minimal (seven items), chest totals 73, 80 and 83 and zero dropped items. Forge and NeoForge test archives each matched 25 production class and mixin entries. Windows console capture replaced the bullet on those two logs. Exact in-game message assertions passed. The three allowlisted loopback servers stopped and their folders were removed after checking their ports.
- Solo gameplay on Forge and NeoForge, older game versions, live server corrections and two-player latency were not exercised for beta.4. Previous evidence is version-specific.

## Beta.3 favorite Shift-click and persistence checks

The owner approved player-only Shift-click transfers. All eight source sets use a single vanilla hotbar swap into an empty slot. The marker follows the entire stack and the cursor stays empty. See [decisions](DECISIONS.md) for the limits. The stable target remains 1.3.0. During beta.3 the test profile remained on beta.2. No beta.3 installation or publication was performed.

- **Restart and world isolation.** Before the Shift-click change, Fabric 26.3 beta.2 passed 12 checks in `versions/26.3/port/runs/persistence-fabric-452447e`. Three separate clients used one game directory. World B with identical slots and chest coordinates did not inherit world A's marks or exclusion. Reopening A restored both inventory and offhand marks and the exclusion. Partial use retained protection. The server consumed the last item and broke a shield. After visibly empty slots, identical replacements were unmarked. This did not test a same-tick replacement. The persistence code did not change in beta.3.
- **Beta.3 multiplayer.** All three Minecraft 26.3 clients passed Survival and Creative Shift-click transfers in both directions on dedicated vanilla servers, along with the double-click regression. Survival also covered a full hotbar, avoiding a merge, a guarded transfer to an open chest and synchronization. Each server verified 73, 80 and 83 stone at three checkpoints and zero drops. Fabric ran the mod plus the separate fixture. Forge and NeoForge ran combined test JARs with 23 production entries each verified against the corresponding beta builds.
- **Server isolation.** The same allowlisted player UUID and a copy of the previous settings were used on two server addresses. Forge saved a marked stack and an exclusion on A. NeoForge on B inherited neither and made different choices. After a full restart Forge loaded the saved player and original choices on A. All server listeners were loopback only. Ports closed and the three server folders were removed.
- **Evidence.** Fabric ran 29 checks under `versions/26.3/port/runs/guest-fabric-406a9a6`. The private extended fixture in `work/shift3/runs/` ran 32 checks each in `guest-forge-4274863` and `guest-neoforge-40f696e`, then three on reconnect in `guest-forge-43a6bd9`. Logs are local. The port guest fixture includes the Shift-click regression. The cross-server extension is local only.
- **Coverage.** All 11 beta.3 packages compiled and passed validation. Older versions have package checks only. No beta.3 solo gameplay run, high-latency shift test, full backpack simulation or third-party modpack certification. The hash list for the newest set is `outputs/SHA256SUMS.txt`. Earlier hash lists have version suffixes.

## Beta.2 double-click fix · 26 December

The owner reported smoother clicks, reliable item switching and the expected split behavior on their regular Fabric 26.3 server with beta.1. They also reported that double-clicking an ordinary stack did nothing when another matching stack was marked. The regression driver reproduced this on beta.1 (`guest-fabric-4b4e9d2`, cursor stayed at seven). The old guard canceled the whole action.

Beta.2 changes all eight source sets. All 11 JARs compiled and passed package validation. The beta.2 checksums are now in SHA256SUMS-beta.2.txt. After validation, the owner requested installation into the existing Fabric 26.3 test copy. Verified beta.2 as the only active Pocket Stack JAR there, with beta.1 and 1.2.0 disabled. Test settings were preserved. The original profile retains 1.2.0. The owner tested beta.2 in the Fabric 26.3 copy and reported that the update worked well.

- 26.3 dedicated tests passed 22 client checks per loader, covering Survival and Creative, with three server inventory checkpoints per run. See `versions/26.3/port/runs/` under `guest-fabric-4d03b12`, `guest-forge-403e848` and `guest-neoforge-45ed9a9`. Fabric ran the actual mod plus the separate fixture. Forge and NeoForge used combined fixtures with all 23 production class and mixin configuration entries verified against each build.
- In Survival, 7 + 9 + 16 loose torches gathered to 32 beside the 32 marked torches. Two marked coal stacks stayed intact while 50 + 20 ordinary coal became 64 + 6. Creative tested both ordinary and favorite starts, including filling a favorite to 64. The server confirmed counts and zero drops. The four local servers including the failing baseline stopped, their ports closed and temporary server directories were removed.
- No beta.2 gameplay checks on older ports, live servers, high latency or third-party mods. The previously recorded solo and shared runs below are beta.1 evidence only. Rebuild older test drivers before running them.

## Evidence for beta.1

| Scope | Result | Evidence and boundaries |
| --- | --- | --- |
| Packaging | 11/11 passed | Reused existing builds. Revalidated manifests, versions, links, temporary icon, Java targets, mixin declarations, archive integrity and exclusions of test code. Beta.1 hashes match outputs/SHA256SUMS-beta.1.txt. Parsed 21 PowerShell scripts. The aggregate rebuild command has not been exercised end to end. |
| 26.3 Fabric local Survival | 46 checks passed | Recovered final run `survival-fabric-c72a3ce`. Includes two F swaps, drag, right-click split and individual placement, offhand Q, rapid movements, settings, range, partial stacks and double chest exclusion. |
| 26.3 Fabric local Creative | 31 checks passed | Recovered `creative-fabric-782e9e4`. Includes Creative tab, favorite transfer to offhand, Alt-click, split, trash, closing and stacking. |
| 26.3 Fabric dedicated | Passed | Handoff run `guest-fabric-4d56ba6` on a local vanilla server. Both clients reached PASS ALL. Three initial server checkpoints confirmed 73, 80 and 83 stone with gravel at 64, distant storage unchanged and zero drops. |
| Shared storage under delay | Passed once | Same dedicated run with two allowlisted non-operators. Observed 299 and 300 ms inbound delay after login, 316 ms overlapping access and one open per player. Double chest held 120 + 13 + 17 = 150 stone across stacks of 64, 64 and 22. Each player retained five marked and four offhand. No drops. |
| 26.3 Forge 66.1.13 | 46 Survival, 31 Creative, 31 dedicated client checks passed | `survival-forge-fc236ae`, `creative-forge-d5a876d`, `guest-forge-4c658c1` |
| 26.3 NeoForge 26.3.0.119 | 46 Survival, 31 Creative, 31 dedicated client checks passed | `survival-neoforge-16b716c`, `creative-neoforge-7ba0685`, `guest-neoforge-457fb47` |
| Older versions | Package checks only for beta | The 1.2.0 matrix in TESTING.md is historical. |

The exact 26.3 Fabric production JAR hash matched both local runs and both multiplayer clients. Counts omit terminal PASS ALL lines. Local evidence is under `versions/26.3/port/runs/<run>/`. See client.log or logs/latest.log for solo tests, checks.log plus client/client.log and peer/client.log for the shared run. These files are private and ignored. The dedicated server listened only on loopback. Its port closed and its temporary world and server folder were removed. The verified, inert server JAR remains in ignored work for reuse.

## Fabric 26.3 inventory and settings comparison

On 26 December, disposable Survival clients ran against separate local vanilla servers with Mod Menu 21.0.3, Inventory Sorter 3.0.4 (double-click sorting enabled), and the other selected UI mods at GUI scale 3. JourneyMap and its web map were omitted. The driver sent mouse events to Minecraft screens with simulated Alt. No hardware input, double-click timing or WAN delay was simulated in this comparison.

| Action | Approved 1.2.0 | 1.3.0-beta.1 |
| --- | --- | --- |
| 24 ordinary inventory and hotbar clicks | All landed | All landed |
| Place five marked items in hotbar with slight drag | Five stayed on cursor until retry | Five placed, still marked |
| Drag five marked items across two empty slots | Neither slot received items | Two per slot, one on cursor |
| Right-click split, then place single items | Both the split and singles inherited marks | Only the original retained its mark |
| Offhand and scan interruption | Outside comparison | Moved favorite to offhand, unmarked, remarked and returned. Manual click picked up six dirt and stopped the scan. |

Both servers verified final player and storage counts and zero drops. The stable run allowed a retry after logging the missed placement. Its final PASS describes item conservation and test completion.

- Mod Menu rendered the beta icon, version, author, instructions and Source link. Website and Issues were enabled. External navigation and the full scrolled link list were not checked.
- F8 showed the server reach notice and solo slider. Checked the hotbar and inventory button controls, saved a targeted exclusion, stacked four gravel into a barrel while the chest stayed at 60 stone, then included the chest again and read back the saved change.
- A separate settings test ran the compiled Prefs class with a disposable game-directory stub. A fresh JVM read saved offsets, marks and an exclusion after legacy import. Both the recognized legacy file and unrelated JSON remained unchanged. This covered file persistence without a full game restart.
- Private evidence under ignored work/mm13/runs/ includes audit-False-4c32969 (stable) and audit-True-46e9b2e (beta), checks.log, client/client.log and screenshots. Two preliminary beta runs stopped at F8 due to test aim and outdated mouse codes. The corrected driver uses Minecraft constants. All four servers were loopback-only, allowlisted and non-op. Ports closed and generated server worlds were removed. Settings fixtures are in work/mm13/74e12be/.

## Forge and NeoForge 26.3 checks · 26 December

Both loaders passed with the same inputs. Their combined test JARs include extra test code. All production class files and the gameplay mixin configuration matched the respective beta JAR byte for byte (23 entries per loader). Solo logs and screenshots are in `versions/26.3/port/runs/`. Both F8 screenshots showed the controls and single-player range notice. Solo checks covered offhand and drop protection, splitting, moving favorites, button placement, partial stacks and double chest exclusions.

The private harness in `work/fml-ui26/` extends GuestCase for this comparison. Its `runs/<run>/client/client.log` and `checks.log` record a single non-operator using Survival then Creative on a dedicated vanilla server per loader. In Survival, F8 excluded the targeted chest, the barrel received four gravel, and F8 restored the chest. Both clients passed 24 rapid clicks, first-try slight drag to hotbar, two-target drag, offhand mark and unmark, right-click split and single placement. Server checkpoints confirmed 73, 80 and 83 stone, 64 gravel, unchanged distant storage and no drops. Both allowlisted loopback servers stopped, ports closed and temporary server folders were removed.

These runs used scripted input in clean clients. They do not cover physical mouse timing, loader-specific mod lists, third-party mod conflicts, mid-scan clicks or simultaneous players under delay on Forge or NeoForge. The two-player delay result above applies to Fabric only.

## Failures, limits and open risks

- First Survival run `survival-fabric-60763d8` failed because the blocked-storage warning hid the exclusion outcome. The combined message passed the later run. A server warning about chat delivery to a closed connection occurred during client disconnect after shared totals were verified.
- The slight-drag failure was reproduced on stable and passed on beta. Intermittent freezes during ordinary clicks remain unconfirmed. The short scripted run cannot establish a performance improvement or rule out conflicts on a real server.
- Shift-click transfers into external menus and placing held favorites in non-player slots remain guarded. F tracks observed hand contents for up to 60 ticks. Identical stacks, server replacement and late corrections can make identity ambiguous. Persistent marks use slot and item ID. Server totals in this test do not guarantee other servers accept predicted transfers.
- An identical replacement without any observed empty slot can be indistinguishable from the original. The initial 60-tick login grace period also delays stale mark cleanup. Failure messages have partial coverage.
- Prior 1.20.1 Forge and NeoForge login timeouts in the stable series remain unexplained. Do not transfer those results to the beta.

## Follow-up

Check hosting status and record the file links. For bug reports include the exact loader, game version, mode and steps. Prioritize reproducible reports of delayed offhand swaps, container access errors or inventory corrections. Keep the human-created icon deferred until the owner approves the artwork.

## Comparison already performed

The [separate PocketStack listing](https://www.curseforge.com/minecraft/mc-mods/pocketstack) by Gabreus_code describes a Fabric 26.4 design with fixed slot pins across worlds, a recipe-book-adjacent button, optional visual and audio cues, and server-assisted transfers supporting more storage types. Its page describes disabling quick stacking without a matching server installation. Our client-only approach trades range for use on ordinary servers, and movable favorites support different layouts per world. The shared legacy configuration filename motivated a migration safeguard. This was a listing comparison only. No competing binary was executed and no performance or reliability claims were verified.
