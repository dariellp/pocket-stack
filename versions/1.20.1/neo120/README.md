# NeoForge 47.1.106 compatibility test

Early NeoForge still uses the Forge loader ID and the Forge 1.20.1 release file. There is no twelfth production JAR. Prepare the [Fabric](../v120/README.md) cache and its assets with `dependencies.ps1 -Assets`, then the [Forge](../forge120/README.md) prerequisites.

The preparation script writes beside itself. Use a fresh ignored runtime directory rather than generating libraries in this source directory. From the repository root in PowerShell 7, for a first setup only, run the following.

```powershell
$neo = './work/neo120'
if (Test-Path $neo) { throw 'Inspect the existing runtime before preparing a new one' }
New-Item -ItemType Directory -Path $neo
Copy-Item ./versions/1.20.1/neo120/prepare.ps1 -Destination $neo
$shared = (Resolve-Path ./versions/1.20.1/v120/cache).Path
& "$neo/prepare.ps1" -Shared $shared
```

The [full build](../../../docs/BUILDING.md#full-build) with `-Tests` runs `align.ps1` from the Forge port to align the remapped test archives with production bytecode, then copies all three files to `work/neo120/build`. The alignment script uses the current directory. Never run it against published files.

After that build use `./check-gameplay.ps1 -Game 1.20.1 -Loader neoforge -Mode survival,creative` from the repository root. The tracked smoke runner supports an explicit `-Runtime` for a prepared directory. Keep generated archives and test worlds private.
