param([string]$Install = "$env:USERPROFILE/curseforge/minecraft/Install",
      [string]$Jdk = 'C:/Program Files/Java/jdk-21', [switch]$Test)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/dependencies.ps1" -Install $Install
$build = "$PSScriptRoot/build"
$run = "$build/$([Guid]::NewGuid().ToString('N'))"
$game = "$cache/named.jar"
$name = 'pocket-stack-1.3.0-fabric-1.20.1'
$tool = "$PSScriptRoot/tools/Remap.java"
$remap = @('-Xmx1400m', '-XX:ActiveProcessorCount=3', '-cp', ($loaderLibs -join ';'), $tool)
if (!(Test-Path -LiteralPath $game) -or (Get-Item $tool).LastWriteTime -gt (Get-Item $game).LastWriteTime) {
    & "$Jdk/bin/java.exe" @remap "$cache/client.jar" "$cache/named.new.jar" "$cache/intermediary.jar" "$cache/client.txt"
    if ($LASTEXITCODE) { throw 'Game remap failed' }
    Move-Item -LiteralPath "$cache/named.new.jar" -Destination $game -Force
}
$paths = @($game) + $loaderLibs + $gameLibs
function Build-PocketJar([string]$Output, [string[]]$Sources, [string]$Resources) {
    $classes = "$run/$Output"
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    $files = foreach ($src in $Sources) {
        (Get-ChildItem -LiteralPath "$PSScriptRoot/$src" -Recurse -Filter '*.java').FullName
    }
    if ($Resources -eq 'resources') { $files = @($files) + "$PSScriptRoot/../../modmenu/PocketMenu.java" }
    & "$Jdk/bin/javac.exe" -implicit:none -sourcepath "$PSScriptRoot/../../modmenu/api" -proc:none -encoding UTF-8 --release 17 -cp ($paths -join ';') -d $classes @files
    if ($LASTEXITCODE) { throw 'Compilation failed' }
    $branding = if ($Resources -eq 'resources') { @('-C',"$PSScriptRoot/../../../publishing",'pocket-stack.png') } else { @() }
    & "$Jdk/bin/jar.exe" --create --file "$run/$Output.jar" -C $classes . -C "$PSScriptRoot/$Resources" . @branding
    if ($LASTEXITCODE) { throw 'Packaging failed' }
    & "$Jdk/bin/java.exe" @remap "$run/$Output.jar" "$build/$Output.jar" "$cache/intermediary.jar" "$cache/client.txt" $game
    if ($LASTEXITCODE) { throw 'Fabric remap failed' }
}
Build-PocketJar $name 'src' 'resources'
if ($Test) {
    $paths += "$run/$name"
    Build-PocketJar 'test-survival' 'test/pocket' 'test/resources'
    Build-PocketJar 'test-creative' @('test/pocket/fixture','creative/pocket') 'test/resources'
}
