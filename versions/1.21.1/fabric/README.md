# Pocket Stack

Standalone, client-side Fabric mod for Minecraft Java 1.21.1. All gameplay logic is in `src/pocket`. The installed reference mod and the older Quick Stack Plus add-on are unnecessary for building and running this project.

## Build on Windows

Use JDK 21. This is an offline build using an existing CurseForge Minecraft Install directory. Run from this port directory in the full repository in PowerShell.

```powershell
.\build.ps1 -Install "$env:USERPROFILE/curseforge/minecraft/Install" -Jdk "C:/Program Files/Java/jdk-21" -Test
```

The release is `build/pocket-stack-<version>-fabric-1.21.1.jar`. Omit `-Test` to skip building the separate test drivers. No build step edits the Minecraft installation.

The local library cache must contain Minecraft 1.21.1 with the matching version JSON and libraries, Fabric Loader 0.19.5, intermediary 1.21.1, Sponge Mixin 0.17.5+mixin.0.8.7, ASM 9.10.1, NeoForm 1.21.1-20240808.144430, the corresponding named Minecraft client, mergetool 2.0.0 API, and the named NeoForge 21.1.251 client and universal compile libraries. See the precise paths in `build.ps1` and `tools/remap.ps1`. The local named class files provide the Java compile classpath. This builds **Fabric only**. The resulting mod contains no Minecraft classes or loader libraries.

`tools/Remap.java` uses Fabric Loader's bundled mapping-io and TinyRemapper. It joins the local named and intermediary maps on official obfuscated symbols. Mixin selectors and shadow fields in this project explicitly use 1.21.1 intermediary names. Recheck them for any Minecraft upgrade.

## Disposable local tests

Build with `-Test` for both `test-only.jar` (Survival) and `test-creative.jar` (Creative). The Fabric driver loads alongside the production JAR. Use the [root runner](../../../docs/TESTING.md) from the repository root with the matching installation.

```powershell
./check-gameplay.ps1 -Game 1.21.1 -Loader fabric -Mode survival,creative
```

The drivers change world contents and options, simulate game input including Alt, check integrated server state and exit. Confirm PASS ALL and review screenshots. Physical shortcuts, other mods and dedicated servers require separate checks. Never distribute test archives or put them in play profiles.
