# Pocket Stack 1.2.0 for Fabric 1.21.11

Install the release JAR in a Minecraft 1.21.11 Fabric client. The isolated tests use Fabric Loader 0.19.5. Alt + left-click toggles a favorite. Use K to stack or F8 for settings. The Creative button is on the player inventory tab.

## Build on Windows

Run PowerShell 7 with JDK 21. The default local paths are in build.ps1. The build needs a local CurseForge library cache with Fabric Loader 0.19.5, Sponge Mixin 0.17.4+mixin.0.8.7 and ASM 9.10.1. The dependencies script reads available cached libraries and fetches missing game files and mappings into this project. It checks their published hashes. Do not distribute cached Minecraft files.

Run the following commands in this folder. Use the release under build with a name beginning with pocket-stack. The other archives are test-only. Omit -Test to skip compiling the drivers. Running the tests launches disposable clients in isolated directories under runs. Never install a test JAR in a play profile.

~~~~powershell
./build.ps1 -Test
./run.ps1 -Mode creative
./run.ps1 -Mode survival
~~~~

The test log should end its PocketSmoke checks with PASS ALL. Inspect the inventory screenshots too. The client simulates Minecraft input including Alt and runs against its own integrated server.
