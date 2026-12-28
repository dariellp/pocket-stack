# Pocket Stack • Minecraft Java 26.3

This client mod adds a Stack button, K for quick stacking, F8 for preferences, and Alt + left-click to toggle favorites. Use the player inventory tab in Creative. Hotbar stacking is off by default. With drop protection on, use ordinary pickup and placement to move a protected stack between player slots. The 2–24 block setting applies to an integrated single-player world. A separate server controls container access and limits the client to visible, reachable storage.

## Windows build

Use PowerShell 7 with a local CurseForge Minecraft installation containing the vanilla 26.3 game, libraries, assets and Java 25 epsilon runtime. This project uses unobfuscated game names. Fabric requires the fabric-loader-0.20.1-26.3 version profile in that installation. The Forge and NeoForge builds use the client patch tools described in loaders/README.md. Set the installation location with -Install if it differs from the default in the scripts.

```powershell
./build.ps1 -Loader fabric
./loaders/prepare.ps1
./build.ps1 -Loader neoforge
./build.ps1 -Loader forge
```

Only prepare the Forge dependencies if needed. The resulting pocket-stack JARs appear in the source folder. Use the one matching your loader. The Forge build uses Java 21 class files for compatibility with its bundled Mixin version. The game still needs Java 25.

## Local integration tests

The test runner expects the default installation location including Fabric. Add -Tests to each build command to compile its fixture. For each loader run the two modes separately. Both create a new directory under runs and launch a client with a temporary offline player. They create and modify disposable worlds, capture screenshots and exit. Never install test JARs into a real game profile.

```powershell
./build.ps1 -Loader fabric -Tests
./run.ps1 -Loader fabric -Mode survival
./run.ps1 -Loader fabric -Mode creative
```

Inspect client.log for [PocketSmoke] PASS ALL and review inventory.png and creative-stack.png under screenshots. On Fabric the test driver is a separate mod. On Forge and NeoForge it is compiled into a separate test-only archive alongside the release classes. These tests generate Minecraft input events and simulate Alt. They do not exercise OS keyboard shortcuts or a public server.
