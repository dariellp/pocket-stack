# Pocket Stack 1.2.0 for Minecraft Forge

This client mod targets Minecraft Java 1.21.1 and Forge 52.1.0. Use only the JAR for the profile's loader. The release contains the mod's own code, language and metadata. It needs no other quick-stack mod.

## Rebuild with Java 21 on Windows

Use a local installation with complete Minecraft 1.21.1 libraries and the official Forge 52.1.0 client installed. The installation root must contain the libraries folder and both version manifests under versions/1.21.1 and versions/1.21.1-forge-52.1.0. If a launcher stores only stub files, use a separate test installation with the [official Forge 1.21.1 installer](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.21.1.html). The scripts do not change this installation. The build reads the client classpath from the two manifests and compiles against the Forge client.

Run in PowerShell 7 from this source directory. Replace the example paths with the corresponding installation and asset directories.

```powershell
.\build.ps1 -Install 'D:/TestMinecraft' -Jdk 'C:/Program Files/Java/jdk-21' -Test
.\smoke.ps1 -Install 'D:/TestMinecraft' -Assets 'D:/TestMinecraft/assets'
```

The release is build/pocket-stack-1.2.0-forge-1.21.1.jar. Omit -Test if building only the release. The test variant contains the same compiled production classes alongside an opt-in test driver, declared separately in the JAR manifest. Never install test-only.jar in a personal profile.

## What the test does

The script creates a new directory under runs and starts the desktop game. It uses a new survival world, simulates Alt at the Minecraft input polling boundary, sends inventory clicks and key actions, and checks item counts on the local server. The client exits once the tests finish. Look for PASS ALL in the run's console.log. This tests the short-range path with the integrated server. A dedicated server and physical keyboard handling are separate compatibility checks.
