# Pocket Stack 1.2.0 for NeoForge

Client-side mod for Minecraft Java 1.21.1. The NeoForge entry point registers the two shortcuts using `RegisterKeyMappingsEvent`. Gameplay and user-interface code is in `src/pocket`. All injection targets use the Mojang names for this version of Minecraft.

## Build on Windows

Use JDK 21 and a local CurseForge Minecraft installation with the 1.21.1 and NeoForge 21.1.251 version manifests and their libraries already cached. The build uses only those local files. It packages the mod's own classes and resources.

```powershell
.\build.ps1 -Install "$env:USERPROFILE/curseforge/minecraft/Install" -Jdk "C:/Program Files/Java/jdk-21"
```

The release JAR is `build/pocket-stack-1.2.0-neoforge-1.21.1.jar`. Install that file in the client profile's mods directory. The Fabric and NeoForge jars are alternatives. Use only the version matching the profile's loader.

## Run the isolated tests

With the same local installation and JDK, run the following from the source directory.

```powershell
.\build.ps1 -Test
.\smoke.ps1
```

Both commands accept the same `-Install` and `-Jdk` paths. The build produces a second JAR by adding the driver and two test mixins to a copy of the release. This keeps package-private tests in the same NeoForge module as the code they exercise. Keep `build/test-only.jar` out of normal profiles.

The smoke script creates a fresh directory under `runs`, launches the NeoForge client with the test copy only, creates a survival world, takes screenshots, checks inventory actions against the integrated server and exits. The console log records each assertion. A successful run ends the checks with `[PocketSmoke] PASS ALL`.

The driver simulates Alt at Minecraft's keyboard polling method. It uses game screens, inventory slots and server-side counts for the checks. The short-range server interaction test uses the integrated server. This does not test an external multiplayer server, a laptop's physical keyboard shortcuts or other mods.
