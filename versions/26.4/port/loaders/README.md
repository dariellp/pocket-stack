# Minecraft 26.4 and 26.4.1 client test dependencies

Run `./prepare.ps1 -Game 26.4.1 -Install $install` and repeat for 26.4. The [port README](../README.md) describes the installation layout. The script checks the official vanilla client and loader installer hashes in [versions.ps1](versions.ps1), verifies library hashes, and runs the client patch steps. It writes to ignored `cache/<game>` directories here. It never installs launcher profiles or starts the game.

| Game | Forge | NeoForge |
| --- | --- | --- |
| 26.4.1 | 68.0.4 | 26.4.1.7-beta |
| 26.4 | 67.0.8 | 26.4.0.34-beta |

`parameters.ps1` accepts the same game and installation parameters, plus `-Loader` and optional `-GameDir`. NeoForge resolves the patched client and universal JARs through its library directory at runtime. The compile classpath includes them explicitly.
