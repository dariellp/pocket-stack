# Pocket Stack for Minecraft Java Edition 1.21.11

The Forge and NeoForge clients share the Java sources under src. Each loader has its own key registration code and mod metadata. The release JARs require the matching loader and Java 21. They do not require Fabric.

## Windows build

Use PowerShell 7 and JDK 21. Scripts assume this directory is at versions/1.21.11/fml in the project. Generated files are kept under work/newloaders in the project root. The setup validates the Minecraft client and mappings, obtains the official [Forge installer](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.21.11.html) and [NeoForge installer](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.11.48/), checks dependency hashes, and applies the client patches. Reusable files from the local CurseForge cache are read only.

Run these commands from this directory. Use `-Jdk` for a custom JDK directory and `-Install` on the preparation script for a custom CurseForge installation.

```powershell
./prepare.ps1 -Assets
./build.ps1 -Loader forge -Tests
./build.ps1 -Loader neoforge -Tests
```

The client builds target Forge 61.2.6 and NeoForge 21.11.48. The release files are `work/newloaders/build/pocket-stack-<version>-forge-1.21.11.jar` and `work/newloaders/build/pocket-stack-<version>-neoforge-1.21.11.jar`. Install only the one matching the Minecraft instance.

## Disposable tests

Omit `-Tests` and `-Assets` if only building release files. The separate test JARs contain drivers that create disposable worlds. Keep them out of play profiles. With the drivers built, each command below uses its own new game directory under work/newloaders/runs. A passing client exits after printing `[PocketSmoke] PASS ALL`.

```powershell
./run.ps1 -Loader forge -Mode survival
./run.ps1 -Loader forge -Mode creative
./run.ps1 -Loader neoforge -Mode survival
./run.ps1 -Loader neoforge -Mode creative
```

Each run writes client.log and error.log in its disposable game directory. The automated scenarios exercise an integrated server and client inventory interactions. They do not test an external multiplayer server.
