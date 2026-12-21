param(
    [Parameter(Mandatory)][string]$Install,
    [Parameter(Mandatory)][string]$Jdk,
    [Parameter(Mandatory)][string]$InputJar,
    [Parameter(Mandatory)][string]$OutputJar
)
$ErrorActionPreference = 'Stop'
$lib = (Resolve-Path -LiteralPath "$Install/libraries").Path
$version = '1.21.1-20240808.144430'
$loader = "$lib/net/fabricmc/fabric-loader/0.19.5/fabric-loader-0.19.5.jar"
$asm = (Get-ChildItem -LiteralPath "$lib/org/ow2/asm" -Recurse -Filter '*-9.10.1.jar').FullName
$intermediary = "$lib/net/fabricmc/intermediary/1.21.1/intermediary-1.21.1.jar"
$named = "$lib/net/neoforged/neoform/$version/neoform-$version-mappings-merged.txt"
$game = "$lib/net/minecraft/client/$version/client-$version-srg.jar"
$patches = "$lib/net/neoforged/neoforge/21.1.251/neoforge-21.1.251-client.jar"
$source = (Resolve-Path -LiteralPath $InputJar).Path
$target = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputJar)
if ($source -eq $target) { throw 'Use a separate output JAR' }
foreach ($path in @($loader, $intermediary, $named, $game, $patches)) {
    if (!(Test-Path -LiteralPath $path -PathType Leaf)) { throw "Missing build dependency $path" }
}
$classpath = (@($loader) + $asm) -join ';'
& "$Jdk/bin/java.exe" '-Xmx1500m' -cp $classpath "$PSScriptRoot/Remap.java" $source $target $intermediary $named $patches $game
if ($LASTEXITCODE -ne 0) { throw "Fabric remapping failed with exit code $LASTEXITCODE" }
