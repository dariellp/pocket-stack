# Release process

## Version naming

Use `MAJOR.MINOR.PATCH` across the project. Choose the next version from the last stable release according to the most significant change.

| Change | Example | When to use it |
| --- | --- | --- |
| Test build | `1.3.0-beta.1`, `1.3.0-beta.2` | Number each distinct build handed to testers. Start at 1 for each new release target. Skip leading zeros. |
| Stable release | `1.3.0` | After testing and approval, remove the beta suffix and rebuild with the final version in the metadata. |
| Patch | `1.3.1` | Fix bugs in a published version without adding features. |
| Minor | `1.4.0` | Add compatible features and reset the patch number. |
| Major | `2.0.0` | Introduce incompatible changes, such as dropping support for an existing configuration format. Reset both smaller numbers. |

Fixes during testing stay on the same target. For example, a change after `1.3.0-beta.2` that needs another test build becomes `1.3.0-beta.3`. Reserve `1.3.1` for fixes after `1.3.0` ships. Routine local builds do not need a new beta number.

Use a single project version sequence. Only ship affected ports. Minecraft versions that skip a compatibility update can join the next applicable patch or feature release directly. For example, a 26.3 build can advance from 1.3.0 to 1.3.2 or 1.4.0 without an intervening 1.3.1 file.

Use the same mod version across equivalent ports. Keep the loader and Minecraft version in the file name, separate from the mod version. For example, `pocket-stack-1.3.0-beta.2-fabric-26.3.jar` becomes `pocket-stack-1.3.0-fabric-26.3.jar` for the stable build. Keep branch names and internal build IDs out of public versions.

Check that loader manifests, build and test scripts, filenames, and release notes agree. For a stable release, use a Git tag such as `v1.3.0` and a listing title such as `Pocket Stack 1.3.0 | 26.3 | Fabric`. Preserve previously distributed artifacts and their checksums. Version selection does not authorize a commit, push, tag or publication.

See the [1.3.0 worksheet](../publishing/1.3.0/README.md) for historical project fields. Keep the unlisted project visibility and disclosure in place.

When updating feedback links, follow the [listing copy and checks](../publishing/feedback.md). Keep prior release descriptions intact.

## Prepare a candidate

1. Start in a separate worktree or copy with reviewed local changes. Protect prior tags, original packages, checksums and listing records. Never replace an already published binary with different bytes under the same version. Inventory existing local outputs before any build.
2. Search for the previous mod version in loader manifests, build, run, verification and guest scripts. Review each occurrence. Leave prior release evidence intact. [check_release.py](../publishing/check_release.py) takes the tag from the 26.3 Fabric manifest. Other ports also embed literal names. Compare the target list with both root runners and [prepare_uploads.py](../publishing/prepare_uploads.py), which expects 11 files.
3. Create `publishing/<stable-target>/` with `summary.txt`, `description.md` and `changelog.md` even for a beta rehearsal. Describe player-visible behavior, limits, upgrade steps and supported loaders. Update the root README, mod metadata and current status as appropriate. Keep changelogs and release hashes for earlier versions intact.
4. For config changes preserve existing keys and disabled preferences, document precedence and backup steps, test legacy and foreign files and restart the client. Explain any incompatible change before choosing the major version. See [migration details](ARCHITECTURE.md#persistence-and-migration).
5. Use the [full build](BUILDING.md#full-build) and [QA matrix](TESTING.md), including dedicated checks where supported. Record failures, retries, private prerequisites and gaps. Check screenshots, player counts and test-class isolation. After beta approval remove the suffix, rebuild and validate the **final** version.

## Package in a fresh workspace

A full normal build must already exist. Use the Python executable from the build guide. The following commands write files. Choose a new staging path each time.

```powershell
./build-release.ps1 -PackageOnly -NoIcon -Python $py
& $py ./publishing/prepare_uploads.py --output ./outputs/ready-new
```

For a beta add `--preview` to the second command and use a separate test directory. Never upload that preview. Packaging checks production metadata, test exclusions, icon content and selected source timestamps. It cannot prove the build corresponds to a Git commit. A logo change can invalidate normal JAR comparisons. Regenerate normal inputs in the working copy rather than editing approved files.

The upload helper checks both normal and icon-free sets, produces `files.csv`, notes, hashes and JARs and uploads nothing. Inspect each row and compare production contents. Save the **distribution** SHA-256 list under the versioned publishing directory. Keep runtime downloads, caches, raw evidence, private artwork sources and staging trees out of Git.

## Verify an existing distribution

Read-only example for the 1.3.0 icon-free files in the original local layout. A clone needs the corresponding JARs first. A matching digest verifies the file against the recorded list, without proving hosting status.

```powershell
$rows = Get-Content ./publishing/1.3.0/SHA256SUMS.txt
if ($rows.Count -ne 11) { throw 'Unexpected release list' }
foreach ($row in $rows) {
    $digest, $name = $row -split '\s+', 2
    if ($name -notmatch '^pocket-stack-1\.3\.0-(fabric|forge|neoforge)-([0-9.]+)\.jar$') { throw $name }
    $file = "./outputs/no-icon/$($Matches[2])/$name"
    if ((Get-FileHash -LiteralPath $file -Algorithm SHA256 -ErrorAction Stop).Hash -ne $digest) { throw $name }
}
```

## Publish only with owner authorization

- **GitHub** Review unstaged, staged and untracked files. Check source, tests, guides, license, issue links, disclosure and approved media. Commit only reviewed changes. Push the intended branch to the [repository](https://github.com/dariellp/pocket-stack) and tag the exact release commit when authorized. Verify the remote tag. A source tag alone does not upload mod files.
- **CurseForge** Use the [existing listing](https://www.curseforge.com/minecraft/mc-mods/pocket-stack) in the [author dashboard](https://authors.curseforge.com/). Upload one stable client JAR per CSV row with its exact loader, game version, title and changelog. Check moderation and available downloads.
- **Modrinth** Add versions to the [existing unlisted project](https://modrinth.com/mod/pocket-stack). Use the same icon-free files and exact tags, retain client-only installation, AI disclosure and visibility. Mod Menu is optional on Fabric. Review [art guidance](ICON_BRIEF.md) and [platform policy](https://support.modrinth.com/en/articles/16551575-disclosure-and-usage-of-ai) before changing artwork.
- **Both sites** The 1.20.1 Forge file also serves NeoForge 47.1.106. Do not substitute an adjacent version or create duplicates. Check existing entries before retrying uploads. Review descriptions, summaries, current gameplay screenshots, captions, links and previous downloads. Record file IDs, moderation outcomes and links. Verify downloaded hashes and smoke-test the installed release in a disposable profile before announcing availability.

See the [CurseForge submission guide](https://support.curseforge.com/support/solutions/articles/9000197241-creating-and-submitting-a-project) and [moderation policy](https://support.curseforge.com/support/solutions/articles/9000197279-moderation-policies).
