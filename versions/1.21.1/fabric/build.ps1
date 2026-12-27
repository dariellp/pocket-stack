param([string]$Install = "$env:USERPROFILE/curseforge/minecraft/Install",
      [string]$Jdk = 'C:/Program Files/Java/jdk-21', [switch]$Test)
$ErrorActionPreference = 'Stop'
$lib = "$Install/libraries"
$base = Get-Content -Raw -LiteralPath "$Install/versions/1.21.1/1.21.1.json" | ConvertFrom-Json
$paths = @("$lib/net/neoforged/neoforge/21.1.251/neoforge-21.1.251-client.jar",
           "$lib/net/neoforged/neoforge/21.1.251/neoforge-21.1.251-universal.jar",
           "$lib/net/neoforged/mergetool/2.0.0/mergetool-2.0.0-api.jar",
           "$lib/net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar",
           "$lib/net/fabricmc/sponge-mixin/0.17.5+mixin.0.8.7/sponge-mixin-0.17.5+mixin.0.8.7.jar")
foreach ($entry in $base.libraries) {
    $path = $entry.downloads.artifact.path
    if ($path -and $path -notmatch 'natives' -and (Test-Path -LiteralPath "$lib/$path")) { $paths += "$lib/$path" }
}
$build = "$PSScriptRoot/build"
$run = "$build/$([Guid]::NewGuid().ToString('N'))"
function Build-PocketJar([string]$Name, [string]$Sources, [string]$Resources) {
    $classes = "$run/$Name"
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    $files = (Get-ChildItem -LiteralPath "$PSScriptRoot/$Sources" -Recurse -Filter '*.java').FullName
    if ($Name -eq 'test-creative') {
        $files=@($files | Where-Object { [IO.Path]::GetFileName($_) -ne 'Smoke.java' }) + "$PSScriptRoot/creative-test/Smoke.java"
    }
    if ($Resources -eq 'resources') { $files = @($files) + "$PSScriptRoot/../../modmenu/PocketMenu.java" }
    & "$Jdk/bin/javac.exe" -implicit:none -sourcepath "$PSScriptRoot/../../modmenu/api" -proc:none -encoding UTF-8 --release 21 -cp ($paths -join ';') -d $classes @files
    if ($LASTEXITCODE) { throw "Compilation failed" }
    $branding = if ($Resources -eq 'resources') { @('-C',"$PSScriptRoot/../../../publishing",'pocket-stack.png') } else { @() }
    & "$Jdk/bin/jar.exe" --create --file "$run/$Name.jar" -C $classes . -C "$PSScriptRoot/$Resources" . @branding
    if ($LASTEXITCODE) { throw "Jar failed" }
    & "$PSScriptRoot/tools/remap.ps1" -Install $Install -Jdk $Jdk -InputJar "$run/$Name.jar" -OutputJar "$build/$Name.jar"
}
Build-PocketJar 'pocket-stack-1.3.0-fabric-1.21.1' 'src' 'resources'
if ($Test) {
    $paths += "$run/pocket-stack-1.3.0-fabric-1.21.1"
    Build-PocketJar 'test-only' 'test/pocket' 'test/resources'
    Build-PocketJar 'test-creative' 'test/pocket' 'test/resources'
}
