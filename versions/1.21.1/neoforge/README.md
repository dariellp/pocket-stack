# Pocket Stack for NeoForge

Client-side mod for Minecraft Java 1.21.1. The NeoForge entry point registers the two shortcuts using `RegisterKeyMappingsEvent`. Gameplay and user-interface code is in `src/pocket`. All injection targets use the Mojang names for this version of Minecraft.

## Build on Windows

Use JDK 21 and a local CurseForge Minecraft installation with the 1.21.1 and NeoForge 21.1.251 version manifests and their libraries already cached. The build uses only those local files. It packages the mod's own classes and resources.

```powershell
.\build.ps1 -Install "$env:USERPROFILE/curseforge/minecraft/Install" -Jdk "C:/Program Files/Java/jdk-21"
```

The release JAR is `build/pocket-stack-<version>-neoforge-1.21.1.jar`. Install that file in the client profile's mods directory. The Fabric and NeoForge jars are alternatives. Use only the version matching the profile's loader.

## Disposable local tests

Build with `-Test` for both `test-only.jar` (Survival) and `test-creative.jar` (Creative). Each test archive includes production classes and a driver in one module. Run that variant alone. Use the [root runner](../../../docs/TESTING.md) from the repository root with the matching installation.

```powershell
./check-gameplay.ps1 -Game 1.21.1 -Loader neoforge -Mode survival,creative
```

The drivers change world contents and options, simulate game input including Alt, check integrated server state and exit. Confirm PASS ALL and review screenshots. Physical shortcuts, other mods and dedicated servers require separate checks. Never distribute test archives or put them in play profiles.
