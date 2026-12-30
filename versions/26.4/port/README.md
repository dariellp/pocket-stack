# Pocket Stack for Java 26.4 and 26.4.1

This port shares one set of gameplay and fixture sources across six builds. Select the exact game version with `-Game` (default 26.4.1). Each JAR declares one Minecraft version. Keep the [1.3.0 behavior](../../../docs/FEATURES.md) for K, F8, favorites, exclusions and multiplayer reach.

## Windows build

Use PowerShell 7, Java 25 epsilon, the matching vanilla client JARs and manifests, libraries, and assets including index 36. The default installation is `$HOME/curseforge/minecraft/Install`. For an isolated installation, use the same layout and supply its absolute path. Fabric builds need the corresponding `fabric-loader-0.20.1-<game>` profile and libraries. [Forge and NeoForge](loaders/README.md) need the patched clients. Forge targets Java 21 bytecode on the Java 25 runtime.

From this directory, with `$install` set to that path, run only the required steps. Never install fixtures in a play profile.

```powershell
$game = '26.4.1'
./build.ps1 -Game $game -Loader fabric -Tests -Install $install
./loaders/prepare.ps1 -Game $game -Install $install
./build.ps1 -Game $game -Loader neoforge -Tests -Install $install
./build.ps1 -Game $game -Loader forge -Tests -Install $install
```

Repeat for 26.4. The build substitutes version tokens in metadata while staging each output. For all six builds and package validation use [the root runner](../../../docs/BUILDING.md#deep-freeze-compatibility-builds).

## Gameplay tests

```powershell
./run.ps1 -Game $game -Loader fabric -Mode survival -Install $install
./run.ps1 -Game $game -Loader fabric -Mode creative -Install $install
```

Repeat with each loader. Check the disposable directory under `runs` for the final PASS ALL marker, inventory.png and creative-stack.png. Fabric loads a separate fixture. The Forge and NeoForge drivers use combined test archives. The Creative test maps player menu indices to widgets starting at armor slot 5 because the picker omits the five crafting slots. Synthetic pointer movement updates the test client without moving the desktop cursor. Use [dedicated tests](../../../docs/TESTING.md#dedicated-paths) for the matching server version.
