param([string]$Install = "$env:USERPROFILE/curseforge/minecraft/Install",
      [string]$Jdk = 'C:/Program Files/Java/jdk-21', [switch]$Test)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/classpath.ps1"
$build = "$PSScriptRoot/build"
$run = "$build/$([Guid]::NewGuid().ToString('N'))"
$compile = (@("$neo-client.jar", "$neo-universal.jar", "$game-srg.jar") + $paths) -join ';'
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
& "$Jdk/bin/jar.exe" --create --file "$build/$jarName.jar" -C "$run/release" . -C "$PSScriptRoot/resources" . -C "$PSScriptRoot/../../../publishing" pocket-stack.png
if ($LASTEXITCODE) { throw 'Release packaging failed' }
if ($Test) {
    # The driver uses package-private hooks. NeoForge forbids the same package in two mods.
    # Add it to a separate, disposable copy of the finished release.
    foreach ($driver in 'test-only','test-creative') {
        Compile-PocketSources "$PSScriptRoot/test/pocket" "$run/$driver" "$build/$jarName.jar;$compile"
        New-Item -ItemType Directory -Path "$run/$driver/META-INF" -Force | Out-Null
        $metadata = Get-Content -Raw -LiteralPath "$PSScriptRoot/resources/META-INF/neoforge.mods.toml"
        $metadata += "`n[[mixins]]`nconfig=`"fixture.mixins.json`"`n"
        [IO.File]::WriteAllText("$run/$driver/META-INF/neoforge.mods.toml", $metadata)
        Copy-Item -LiteralPath "$build/$jarName.jar" -Destination "$build/$driver.jar" -Force
        & "$Jdk/bin/jar.exe" --update --file "$build/$driver.jar" -C "$run/$driver" . -C "$PSScriptRoot/test/resources" .
        if ($LASTEXITCODE) { throw 'Test packaging failed' }
    }
}
