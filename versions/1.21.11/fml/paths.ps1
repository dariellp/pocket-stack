$root=$PSScriptRoot
$cache=[IO.Path]::GetFullPath("$root/../../../work/newloaders")
$lib="$cache/libraries"
$forge='1.21.11-61.2.6'
$neo='21.11.48'
$patchedNeo="$lib/net/neoforged/minecraft-client-patched/$neo/minecraft-client-patched-$neo.jar"
$patchedForge="$lib/net/minecraftforge/forge/$forge/forge-$forge-client.jar"
