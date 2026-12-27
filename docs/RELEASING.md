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

Use the same mod version across equivalent ports. Keep the loader and Minecraft version in the file name, separate from the mod version. For example, `pocket-stack-1.3.0-beta.2-fabric-26.3.jar` becomes `pocket-stack-1.3.0-fabric-26.3.jar` for the stable build. Keep branch names and internal build IDs out of public versions.

Check that loader manifests, build and test scripts, filenames, and release notes agree. For a stable release, use a Git tag such as `v1.3.0` and a listing title such as **Pocket Stack 1.3.0 — Inventory & Favorites Update**. Preserve previously distributed artifacts and their checksums. Version selection does not authorize a commit, push, tag or publication.

See the [1.3.0 worksheet](../publishing/1.3.0/README.md) for the current file matrix and Modrinth process. Keep the unlisted project visibility and disclosure in place.

## Release checklist

1. Pick the game and loader. Build from the matching source directory. Keep the development JAR, mappings and Minecraft downloads local.
2. Run both local modes. Check the visible Stack button, gold markers, K, F8, the 12- and 22-block comparison, matching stacks, and restoration after closing. Run the dedicated fixture where supported. Record the precise coverage in TESTING.md.
3. Inspect each JAR for loader metadata, version, mixin config and production classes. Exclude test code and all Minecraft dependencies. Record SHA-256 with `Get-FileHash`.
4. Review `git status`, `git diff` and `git diff --cached`. Commit only source, tooling, documentation and approved media. Push to the [public repository](https://github.com/dariellp/pocket-stack). Tag the commit used for the release and preserve the matching build outputs.
5. Use one CurseForge Minecraft Mods project. Match the listing, issue tracker, source, logo, and license to this repository. Upload each release JAR separately with its exact Minecraft and loader tags. The 1.20.1 Forge binary also runs on NeoForge 47.1.106. Do not tag a different game version because its number looks similar.
6. Check moderation and file status in the [author dashboard](https://authors.curseforge.com/). A submission can require changes. Verify the approved public download before announcing it.
7. Keep bug reports reproducible. Ask for the build, loader, game mode, inventory slot and steps. Never request passwords, private server addresses or unredacted account logs.

See the [CurseForge submission guide](https://support.curseforge.com/support/solutions/articles/9000197241-creating-and-submitting-a-project) and [moderation policy](https://support.curseforge.com/support/solutions/articles/9000197279-moderation-policies).
