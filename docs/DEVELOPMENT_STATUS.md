# Current status · Pocket Stack

## Release baseline

- **1.3.0** remains the release for Minecraft 26.3 and older supported versions. Tag `v1.3.0` points to `9cca800`. The subsequent listing and screenshot update is `cd84972`. Preserve `v1.2.0` (`57c8b18`) and both generations of checksums.
- The release record covers 11 JARs for 12 game and loader combinations. GitHub release asset hashes matched the [distribution manifest](../publishing/1.3.0/SHA256SUMS.txt) at publication. The submission record lists 11 files on each mod site. It does not confirm later moderation or download status. Keep Modrinth unlisted. The upload CSV is a generated worksheet, excluded from Git. See [release materials](../publishing/1.3.0/README.md).
- **1.3.1** adds [Deep Freeze compatibility](../versions/26.4/port/README.md) for Java 26.4 and 26.4.1. GitHub release `v1.3.1` points to `16c762e`. All six GitHub and CurseForge CDN downloads matched the manifest. CurseForge files and the unlisted Modrinth project were under review at submission. See the [release record](../publishing/1.3.1/README.md).

## Player feedback preparation

The README and GitHub issue templates invite bug reports and suggestions. CurseForge comments are enabled. The published seven-question survey loaded signed out without owner details. Email collection and public response summaries are off. Keep editor links and responses out of Git. See [listing copy and checks](../publishing/feedback.md).

## Checkout transition

The historical `development/1.3.0` worktree is retained for recovery. Its older documentation and private artwork are separate from this checkout. Keep it intact until at least one development and testing cycle succeeds from the primary folder and any remaining local dependencies have been accounted for. Do not switch to it for routine work.

The first primary-checkout cycle started from `fb717e2`. Both new game manifests were present, but client JARs, Fabric profiles, libraries and asset index 36 were missing. Prepared a separate ignored installation under `work/264`, with matching server JARs in `work` and version-specific Forge and NeoForge patch caches in the new port. The [build guide](BUILDING.md) describes the layout. The earlier 1.21.1 dedicated scripts still need a portability review.

## Evidence and gaps

[1.3.1-beta.1 QA](TESTING.md#131-beta1-compatibility-checks--29-december-2026) passed 12 local and six shared cases after correcting Creative test inputs and retrying one Forge 26.4 peer offhand-marking failure. The original miss remains unexplained. See the additional 1.3.1 offhand checks below the beta results. No personal profiles were modified.

[Final QA](TESTING.md) records 24 local Survival/Creative runs and 12 dedicated combinations, including two delayed clients on each 26.3 loader. The [beta history](HISTORY_1.3.0.md) preserves fixes, rejected assumptions and owner feedback. On a real Fabric 26.3 server the owner reported smoother interaction and successful splitting, filtered collection, hand swaps, Shift-click, exclusion persistence and multi-container deposits during beta testing. Other ports do not inherit that human coverage.

The pre-consolidation documentation review checked 24 saved local and three shared results. An isolated Fabric 26.3 test build using installed dependencies passed normal package validation. All 11 saved icon-free distributions passed structural and checksum checks. The old worktree's normal packages failed an icon comparison after a local artwork change. The published files omit that artwork. During consolidation, the archived 1.2.0 and 1.3.0 release sets matched their recorded hashes. No gameplay tests were rerun for consolidation.

## Open risks and suggested priorities

1. **Inventory integrity first.** Investigate any reproducible loss, duplicate, missed click, late correction or delayed F swap using [conservation checks](PLAYTEST.md). The slight-drag regression was fixed. The original intermittent stall was never conclusively attributed. Identical item replacement and server corrections remain limits.
2. **Dedicated test recovery.** A private copy of `client.ps1`, `guest.ps1`, `prepare.ps1` and `Smoke.java` plus three loader logs was located in the older checkout under `work/mp1211/` and backed up separately. These scripts are outside Git. Review dependencies, privacy and loopback safeguards, then port and validate them before claiming reproducible 1.21.1 dedicated coverage. Recreate only missing pieces.
3. **Fresh-machine builds.** Verify the documented setup from a clean machine without inherited caches. Consider a read-only environment checker for Java, loaders, local libraries, assets and missing paths. Package validation is a separate step.
4. **Cross-port reliability.** Check behavior across affected source sets with targeted tests, then the release matrix. 1.20.1 Forge and NeoForge sometimes timed out at login before successful retries. No guaranteed runtime fix is known. Modpacks, permission plugins, sustained latency and packet loss remain gaps.
5. **Release maintenance.** Confirm hosted file IDs and download hashes when next reviewing listings. Consider a read-only package check and a single version source to reduce drift. These priorities are proposals, not an active development assignment.
6. **Owner choices.** Select the next update based on reports. More visual polish and broader storage support remain ideas. No server extension, new version support or listing change is authorized by these notes.

## Branding

The GitHub README uses the [storefront logo](pocket-stack-logo.png) shown on CurseForge and Modrinth. The temporary development icon in `publishing/pocket-stack.png` remains a separate build input. Keep editable assets private and distribution packages icon-free pending a separate artwork decision. See the [artist brief](ICON_BRIEF.md).

## Comparison already performed

The [separate PocketStack listing](https://www.curseforge.com/minecraft/mc-mods/pocketstack) by Gabreus_code describes a Fabric 26.4 design with fixed slot pins across worlds, a recipe-book-adjacent button, optional visual and audio cues, and server-assisted transfers supporting more storage types. Its page describes disabling quick stacking without a matching server installation. Our client-only approach trades range for use on ordinary servers, and movable favorites support different layouts per world. The shared legacy configuration filename motivated a migration safeguard. This was a listing comparison only. No competing binary was executed and no performance or reliability claims were verified.
