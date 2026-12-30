# Building from a checkout

Use Windows PowerShell 7 (`pwsh`), a local CurseForge Minecraft installation and a desktop session for gameplay runs. The scripts use installed clients, version manifests, assets, Java tools and loader caches. Git alone cannot supply those. Obtain game and loader files from their official sources. Keep the repository layout, including `versions/modmenu` and `publishing/pocket-stack.png`. Run root commands from the checkout containing `build-release.ps1`.

## Smallest first build

Use a separate development checkout or scratch copy for the same version as an approved build. Even targeted builds write local files. Confirm the branch and local work first. The example uses the default CurseForge path and its Java 25 epsilon runtime.

```powershell
git worktree list
git status -sb
$install = "$HOME/curseforge/minecraft/Install"
Test-Path "$install/versions/fabric-loader-0.20.1-26.3"
Test-Path "$install/runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon/bin/javac.exe"
./versions/26.3/port/build.ps1 -Loader fabric -Tests -Install $install
```

If the profile or libraries are missing, prepare a vanilla 26.3 client and matching Fabric Loader first. Check the [classpath](../versions/26.3/port/classpath.ps1) for exact inputs. Look for `pocket-stack-<version>-fabric-26.3.jar` in the port folder. `-Tests` compiles fixtures without starting Minecraft. See [QA](TESTING.md) to launch. Treat all drivers and intermediate mappings as private test material.

## Port prerequisites

Open only the applicable README. Port-local commands assume the working directory in that README. Installation overrides on an individual build do not propagate to every launcher.

| Game | Build setup and fixture switches |
| --- | --- |
| 26.4 and 26.4.1 | [Shared port](../versions/26.4/port/README.md) uses Java 25 and one set of sources. Prepare both exact client versions, Fabric profiles and patched clients separately. |
| 26.3 | [Shared port](../versions/26.3/port/README.md) uses Java 25 and named game classes. For [Forge/NeoForge](../versions/26.3/port/loaders/README.md) prepare patched clients first. Forge targets Java 21 bytecode. Use `-Loader` and `-Tests`. |
| 1.21.11 | JDK 21. [Fabric](../versions/1.21.11/v12111/README.md) uses `-Test` and remapping. [Forge/NeoForge](../versions/1.21.11/fml/README.md) use `prepare.ps1 -Assets`, `-Loader` and `-Tests` with `work/newloaders`. |
| 1.21.1 | JDK 21. Separate [Fabric](../versions/1.21.1/fabric/README.md), [Forge](../versions/1.21.1/forge/README.md) and [NeoForge](../versions/1.21.1/neoforge/README.md) caches and `-Test` builds. Fabric compilation also needs local named NeoForge libraries. Forge needs complete manifests and a patched client. |
| 1.20.1 | JDK 21 targeting 17. [Fabric](../versions/1.20.1/v120/README.md) supplies shared assets. [Forge](../versions/1.20.1/forge120/README.md) produces the shared binary. Both use `-Test`. Prepare the separate [NeoForge fixture](../versions/1.20.1/neo120/README.md) for 47.1.106. |

## Deep Freeze compatibility builds

Use the [port instructions](../versions/26.4/port/README.md) to prepare dependencies. From the root, run `./build-release.ps1 -DeepFreeze -Tests -NoIcon -Python $py -Install264 $install` with a Python 3.11+ executable and an absolute installation path. To validate and stage existing builds, replace `-Tests` with `-PackageOnly`. The separate `outputs/deep-freeze/no-icon` tree contains six JARs and SHA256SUMS.txt. The upload worksheet for 1.3.0 does not cover this release.

## Full 1.3.0 build

In an isolated checkout with the above prerequisites, use Python 3.11+ with `tomllib`. If `python` is a Windows alias, set `$py` to a working executable path. `-Forge1211Install` is the **1.21.1** Forge install override. The examples assume the default installation. If it is incomplete, pass `-Forge1211Install` with the absolute path of the prepared installation to both the build and gameplay runners. A sibling runtime from a previous checkout may be elsewhere.

```powershell
$py = 'python'
& $py -c "import tomllib"
./build-release.ps1 -Tests -Python $py
```

[build-release.ps1](../build-release.ps1) orchestrates the matrix, aligns 1.20.1 test bytecode, copies the early NeoForge fixtures and runs [check_release.py](../publishing/check_release.py). Prepared caches are required. The first error may identify an installation problem rather than a source problem. Read the failing port script before rerunning the entire matrix.

**Output safety.** Both a full build and `-PackageOnly` can rewrite packages and checksums under `outputs/`. `-NoIcon` selects `outputs/no-icon/`. Preserve approved sets separately. For comparison without repackaging see [release verification](RELEASING.md#verify-an-existing-distribution). Compilation and package checks alone cannot detect a missing runtime injection.
