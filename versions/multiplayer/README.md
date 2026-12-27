# Local multiplayer regression test

This Windows PowerShell 7 fixture uses Java 21 and disposable Minecraft directories. It changes inventory and game mode, places blocks, and stops both processes. Never use these test JARs in a normal profile. The only server address is 127.0.0.1. The offline profile is suitable only on a trusted PC with no port forwarding or proxies.

Use the matching build instructions in the version directories first. The prepared development caches are private and excluded from Git. Use the absolute path to versions/1.20.1 or versions/1.21.11 for LegacyRoot as appropriate. Prepare Fabric with -Test and its assets and intermediary runtime. The named Fabric classes are used to compile the driver. For 1.21.11 use fml/build.ps1 -Tests for each FML loader and its work/newloaders cache. For 1.20.1 use the aligned test-survival.jar and libraries from neo120 under work/neo120. Its test JAR is shared with Forge. Keep actual release files under outputs/<game> with checksums matching outputs/SHA256SUMS.txt. The separate icon-free upload set is recorded in publishing/1.3.0/SHA256SUMS.txt.

For each combination, run from this directory with a trusted local cache. The game argument is 1.20.1 or 1.21.11. On 1.20.1, prepare the forge driver once for both Forge and NeoForge. Use the actual loader name for guest.ps1.

~~~powershell
./prepare.ps1 -Game 1.21.11 -Loader fabric -LegacyRoot $cacheRoot
./guest.ps1 -Game 1.21.11 -Loader fabric -LegacyRoot $cacheRoot -Jar $officialServerJar -AcceptEula
~~~

Only use -AcceptEula if you agree to the [Minecraft EULA](https://www.minecraft.net/en-us/eula). Supply the corresponding official server JAR from the Mojang manifest. Launcher scripts check its SHA-1 before startup. The drivers replace the Smoke class in a disposable copy of the test JAR. They never patch the distributed JAR.

Require PASS ALL and a closed port in checks.log. Review the server log and client/client.log for mismatches and timeouts. Preserve only the evidence you need, then remove the temporary server folders and downloads. Logs may contain local paths and other private details.
