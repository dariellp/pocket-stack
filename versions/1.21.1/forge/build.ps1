param([string]$Install = "$env:USERPROFILE/curseforge/minecraft/Install",
      [string]$Jdk = 'C:/Program Files/Java/jdk-21', [switch]$Test)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/classpath.ps1"
$build = "$PSScriptRoot/build"
$run = "$build/$([Guid]::NewGuid().ToString('N'))"
$compile = $paths -join ';'
function Compile-PocketSources([string]$Root, [string]$Destination, [string]$Dependencies) {
    New-Item -ItemType Directory -Path $Destination -Force | Out-Null
    $files = (Get-ChildItem -LiteralPath $Root -Recurse -Filter '*.java').FullName
    & "$Jdk/bin/javac.exe" -proc:none -encoding UTF-8 --release 21 -cp $Dependencies -d $Destination @files
    if ($LASTEXITCODE) { throw 'Compilation failed' }
}
Compile-PocketSources "$PSScriptRoot/src" "$run/release" $compile
$manifest="Manifest-Version: 1.0`nMixinConfigs: pocketstack.mixins.json"
Set-Content -LiteralPath "$run/release.mf" -Value "$manifest`n" -Encoding ascii
& "$Jdk/bin/jar.exe" --create --file "$build/$jarName.jar" --manifest "$run/release.mf" -C "$run/release" . -C "$PSScriptRoot/resources" .
if ($LASTEXITCODE) { throw 'Release packaging failed' }
if ($Test) {
    Compile-PocketSources "$PSScriptRoot/test/pocket" "$run/driver" "$build/$jarName.jar;$compile"
    Set-Content -LiteralPath "$run/test.mf" -Value "$manifest,fixture.mixins.json`n" -Encoding ascii
    & "$Jdk/bin/jar.exe" --create --file "$build/test-only.jar" --manifest "$run/test.mf" -C "$run/release" . -C "$PSScriptRoot/resources" . -C "$run/driver" . -C "$PSScriptRoot/test/resources" .
    if ($LASTEXITCODE) { throw 'Test packaging failed' }
}
