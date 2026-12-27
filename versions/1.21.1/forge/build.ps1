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
    if ($Destination -eq "$run/test-creative") {
        $files=@($files | Where-Object { [IO.Path]::GetFileName($_) -ne 'Smoke.java' }) + "$PSScriptRoot/creative-test/Smoke.java"
    }
    & "$Jdk/bin/javac.exe" -proc:none -encoding UTF-8 --release 21 -cp $Dependencies -d $Destination @files
    if ($LASTEXITCODE) { throw 'Compilation failed' }
}
Compile-PocketSources "$PSScriptRoot/src" "$run/release" $compile
$manifest="Manifest-Version: 1.0`nMixinConfigs: pocketstack.mixins.json"
Set-Content -LiteralPath "$run/release.mf" -Value "$manifest`n" -Encoding ascii
& "$Jdk/bin/jar.exe" --create --file "$build/$jarName.jar" --manifest "$run/release.mf" -C "$run/release" . -C "$PSScriptRoot/resources" . -C "$PSScriptRoot/../../../publishing" pocket-stack.png
if ($LASTEXITCODE) { throw 'Release packaging failed' }
if ($Test) {
    foreach ($driver in 'test-only','test-creative') {
        Compile-PocketSources "$PSScriptRoot/test/pocket" "$run/$driver" "$build/$jarName.jar;$compile"
        Set-Content -LiteralPath "$run/test.mf" -Value "$manifest,fixture.mixins.json`n" -Encoding ascii
        & "$Jdk/bin/jar.exe" --create --file "$build/$driver.jar" --manifest "$run/test.mf" -C "$run/release" . -C "$PSScriptRoot/resources" . -C "$PSScriptRoot/../../../publishing" pocket-stack.png -C "$run/$driver" . -C "$PSScriptRoot/test/resources" .
        if ($LASTEXITCODE) { throw 'Test packaging failed' }
    }
}
