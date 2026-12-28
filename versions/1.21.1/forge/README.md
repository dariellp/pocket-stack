# Pocket Stack for Minecraft Forge

This client mod targets Minecraft Java 1.21.1 and Forge 52.1.0. Use only the JAR for the profile's loader. The release contains the mod's own code, language and metadata. It needs no other quick-stack mod.

## Rebuild with Java 21 on Windows

Use a local installation with complete Minecraft 1.21.1 libraries and the official Forge 52.1.0 client installed. The installation root must contain the libraries folder and both version manifests under versions/1.21.1 and versions/1.21.1-forge-52.1.0. If a launcher stores only stub files, use a separate test installation with the [official Forge 1.21.1 installer](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.21.1.html). The scripts do not change this installation. The build reads the client classpath from the two manifests and compiles against the Forge client.

Run in PowerShell 7 from this source directory. Replace the example paths with the corresponding installation and asset directories.

```powershell
.\build.ps1 -Install 'D:/TestMinecraft' -Jdk 'C:/Program Files/Java/jdk-21' -Test
.\smoke.ps1 -Install 'D:/TestMinecraft' -Assets 'D:/TestMinecraft/assets'
```

The release is `build/pocket-stack-<version>-forge-1.21.1.jar`. Omit -Test if building only the release. The test variant contains the same compiled production classes alongside an opt-in test driver, declared separately in the JAR manifest. Keep both test variants out of personal profiles.

## Disposable local tests

Build with `-Test` for both `test-only.jar` (Survival) and `test-creative.jar` (Creative). Each test archive includes production classes and a driver in one module. Run that variant alone. Use the [root runner](../../../docs/TESTING.md) from the repository root with the matching installation.

```powershell
./check-gameplay.ps1 -Game 1.21.1 -Loader forge -Mode survival,creative
```

The drivers change world contents and options, simulate game input including Alt, check integrated server state and exit. Confirm PASS ALL and review screenshots. Physical shortcuts, other mods and dedicated servers require separate checks. Never distribute test archives or put them in play profiles.
