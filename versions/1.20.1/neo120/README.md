# NeoForge 47.1.106 compatibility test

Use the same release file as Forge 1.20.1. This early NeoForge client still uses the loader identifier forge. Build the sibling forge120 with -Test first. Populate v120/cache/assets using the sibling Fabric dependencies.ps1 with -Assets. From this directory run the following commands in PowerShell 7.

~~~powershell
./prepare.ps1
New-Item -ItemType Directory -Force build
Copy-Item ../forge120/build/*.jar build
./align.ps1
./verify.ps1 -Test
./smoke.ps1 -Mode survival
./smoke.ps1 -Mode creative
~~~

The alignment script copies release bytecode into the two test archives because remapping may produce different local parameter names. Only run it in this directory on the copies. Keep all generated JARs and test worlds out of Git.
