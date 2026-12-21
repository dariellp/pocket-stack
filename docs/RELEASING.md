# Release process

1. Pick the game and loader. Build from the matching source directory. Keep the development JAR, mappings and Minecraft downloads local.
2. Run both local modes. Check the visible Stack button, gold markers, K, F8, the 12- and 22-block comparison, matching stacks, and restoration after closing. Run the dedicated fixture where supported. Record the precise coverage in TESTING.md.
3. Inspect each JAR for loader metadata, version, mixin config and production classes. Exclude test code and all Minecraft dependencies. Record SHA-256 with `Get-FileHash`.
4. Review `git status`, `git diff` and `git diff --cached`. Commit only source, tooling, documentation and approved media. Push to the [public repository](https://github.com/dariellp/pocket-stack). Tag the commit used for the release and preserve the matching build outputs.
5. Use one CurseForge Minecraft Mods project. Match the listing, issue tracker, source, logo, and license to this repository. Upload each release JAR separately with its exact Minecraft and loader tags. The 1.20.1 Forge binary also runs on NeoForge 47.1.106. Do not tag a different game version because its number looks similar.
6. Check moderation and file status in the [author dashboard](https://authors.curseforge.com/). A submission can require changes. Verify the approved public download before announcing it.
7. Keep bug reports reproducible. Ask for the build, loader, game mode, inventory slot and steps. Never request passwords, private server addresses or unredacted account logs.

See the [CurseForge submission guide](https://support.curseforge.com/support/solutions/articles/9000197241-creating-and-submitting-a-project) and [moderation policy](https://support.curseforge.com/support/solutions/articles/9000197279-moderation-policies).
