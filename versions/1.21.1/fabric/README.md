# Pocket Stack 1.2.0

Standalone, client-side Fabric mod for Minecraft Java 1.21.1. All gameplay logic is in `src/pocket`. The installed reference mod and the older Quick Stack Plus add-on are unnecessary for building and running this project.

## Build on Windows

Use JDK 21. This is an offline build using an existing CurseForge Minecraft Install directory. Run from the extracted source folder in PowerShell.

```powershell
.\build.ps1 -Install "$env:USERPROFILE/curseforge/minecraft/Install" -Jdk "C:/Program Files/Java/jdk-21" -Test
```

The release is `build/pocket-stack-1.2.0-fabric-1.21.1.jar`. Omit `-Test` to skip building the separate test driver. No build step edits the Minecraft installation.

The local library cache must contain Minecraft 1.21.1 with the matching version JSON and libraries, Fabric Loader 0.19.5, intermediary 1.21.1, Sponge Mixin 0.17.5+mixin.0.8.7, ASM 9.10.1, NeoForm 1.21.1-20240808.144430, the corresponding named Minecraft client, mergetool 2.0.0 API, and the named NeoForge 21.1.251 client and universal compile libraries. See the precise paths in `build.ps1` and `tools/remap.ps1`. The local named class files provide the Java compile classpath. This builds **Fabric only**. The resulting mod contains no Minecraft classes or loader libraries.

`tools/Remap.java` uses Fabric Loader's bundled mapping-io and TinyRemapper. It joins the local named and intermediary maps on official obfuscated symbols. Mixin selectors and shadow fields in this project explicitly use 1.21.1 intermediary names. Recheck them for any Minecraft upgrade.

## Test in a disposable instance only

Create an isolated 1.21.1 Fabric profile with a fresh game directory, no existing saves, and no other mods. Put the built release and `build/test-only.jar` there. Add the Java argument `-Dpocketstack.disposable=true` **only in that test profile**. Set `onboardAccessibility:false`, `pauseOnLostFocus:false`, `guiScale:2`, `renderDistance:4` and `tutorialStep:none` in its options.txt, and use a 1000 × 620 window. Start the client. The driver creates a new survival world, changes its contents and settings, captures inventory and settings screenshots, and exits automatically. Read the lines containing `[PocketSmoke]` in logs/latest.log. A pass ends with `PASS ALL`. Never distribute the test driver as part of the mod.

The driver uses real game screens, local server state, and vanilla click and key handling. It simulates left Alt at the Minecraft input polling boundary. The normal-reach path is exercised against the integrated server. A dedicated server, custom server menus, mod packs, and OS key interception are separate compatibility checks.
