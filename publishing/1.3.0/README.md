# Pocket Stack 1.3.0 • publishing worksheet

**Historical worksheet.** Preserve the released files. For a new version use the [current release guide](../../docs/RELEASING.md). The [recorded hashes](SHA256SUMS.txt) cover the icon-free distribution. The CSV is generated locally. The preparation steps below describe this release only.

This directory contains the release materials for the existing projects. Use the same version and file on both platforms. The preview is a rehearsal and must never be published as a stable release.

## Owner review

- Playtest the latest build with the checklist in docs/PLAYTEST.md. Confirm the success cue, slider, outline visibility and multiplayer reach. Approve the final behavior before changing version numbers.
- Use the current project identity, owner dariellp, license All Rights Reserved, source and issue links. Preserve the current listing visibility, galleries and branding. Keep temporary artwork out of new distribution files pending owner-approved human art.
- Review the AI disclosure with the owner. Keep Modrinth unlisted with the AI content disclosure. Do not add generated images to the listing. [Modrinth's disclosure and AI rules](https://support.modrinth.com/en/articles/16551575-disclosure-and-usage-of-ai)
- Confirm the previously approved file set remains available. Do not delete old files. Publish only after explicit authorization for each destination.

## Local preparation after approval

1. For the 1.3.0 stable build change all beta tags in source manifests and build and test filenames to 1.3.0 in the development worktree. Rebuild with the documented dependencies. Run both local modes and the applicable server tests. Review the scope in docs/DEVELOPMENT_STATUS.md. Keep checksum records for earlier builds.
2. Run the checks below from the repository root. Set $py to a Python 3.11+ interpreter. Add -Forge1211Install with the prepared absolute path to both runners if needed. For a beta rehearsal add --preview and use a separate new directory. The script refuses a stable package for a beta tag and will not replace an existing directory.
3. Compare packaged hashes with the approved files. The icon-free distribution includes all production classes and omits the temporary artwork. Keep preview files and personal paths out of the release. Review the Git diff, including untracked sources, before an approved commit, push and tag.

```powershell
./build-release.ps1 -Tests -Python $py
./check-gameplay.ps1 -Game 26.3,1.21.11,1.21.1,1.20.1 -Loader fabric,forge,neoforge -Mode survival,creative
./build-release.ps1 -PackageOnly -NoIcon -Python $py
& $py ./publishing/prepare_uploads.py --output ./outputs/ready-1.3.0
```

## Project fields

- [CurseForge](https://www.curseforge.com/minecraft/mc-mods/pocket-stack) · [Author dashboard](https://authors.curseforge.com/)
- [Modrinth](https://modrinth.com/mod/pocket-stack) · retain unlisted visibility and existing disclosure
- [Source](https://github.com/dariellp/pocket-stack) · [Issues](https://github.com/dariellp/pocket-stack/issues)
- Copy summary.txt and description.md into the existing projects after review. Use changelog.md on each version. Keep disclosure in the project description. Leave client-only installation clear. Mod Menu is optional for Fabric.
- Use files.csv for exact filenames, Minecraft versions and loader choices. One file per row per platform. The 1.20.1 Forge build also targets NeoForge 47.1.106. If the platform does not offer the exact combination, pause and verify its options before assigning tags. Never mark an adjacent Minecraft version.
- Confirm 11 releases on each platform without duplicate entries. Record file IDs, moderation results and public or unlisted links. Once approved, compare the download checksum and install the appropriate file in a disposable profile before announcing it.
