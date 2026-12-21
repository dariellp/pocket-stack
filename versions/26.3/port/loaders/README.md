# Minecraft 26.3 client test dependencies

These PowerShell 7 scripts expect an existing Minecraft Java Edition 26.3 installation on Windows x64. The default installation folder is the CurseForge Minecraft Install folder under the current Windows profile. Both scripts accept `-Install` to select a different folder. The Java 25 runtime should be in the installation's `runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon` directory.

Run `./prepare.ps1` in a new copy of this folder. It validates the vanilla 26.3 client, obtains [NeoForge 26.3.0.119](https://maven.neoforged.net/releases/net/neoforged/neoforge/26.3.0.119/) and [Forge 66.1.13](https://files.minecraftforge.net/net/minecraftforge/forge/index_26.3.html), checks the installer hashes, and verifies the dependencies against each installer's manifest. It invokes only the client patch steps. All downloaded and generated files stay beside the scripts. It never installs a launcher profile or starts Minecraft.

`./parameters.ps1 -Loader neoforge -GameDir <path>` returns a launch description. Use `-Loader forge` for Forge. Use the `Classpath` property when compiling. The `RuntimeClasspath` property is separate because NeoForge locates the patched game and universal JARs through its library directory. The `Arguments` array is for an offline disposable test launch with the indicated working directory. It excludes custom test flags.

Keep generated files private. Only the scripts and this README belong in source archives.
