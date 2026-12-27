param([Parameter(Mandatory)][ValidateSet('forge','neoforge')][string]$Loader,
      [string]$Jdk='C:/Program Files/Java/jdk-21',[switch]$Tests,[switch]$CheckOnly)
$ErrorActionPreference='Stop'
. "$PSScriptRoot/paths.ps1"
$cp=(& "$root/parameters.ps1" -Loader $Loader).Classpath
$build="$cache/build/$Loader-$([guid]::NewGuid().ToString('N').Substring(0,8))"
$release="$cache/build/pocket-stack-1.3.0-$Loader-1.21.11.jar"
New-Item -ItemType Directory -Force -Path "$build/classes" | Out-Null
$files=(Get-ChildItem "$root/src" -Recurse -Filter '*.java').FullName+@("$root/$Loader/pocket/PocketStackMod.java")
Get-ChildItem "$root/resources","$root/$Loader/resources" | Copy-Item -Destination "$build/classes" -Recurse -Force
& "$Jdk/bin/javac.exe" '-J-XX:ActiveProcessorCount=3' --release 21 -proc:none -encoding UTF-8 -cp $cp -d "$build/classes" @files
if ($LASTEXITCODE) { throw 'Compilation failed' }
function Write-PocketArchive($path,$configs) {
    $jarArgs=@('cf',$path)
    if ($Loader -eq 'forge') {
        @('Manifest-Version: 1.0',"MixinConfigs: $configs",'') | Set-Content "$build/manifest.mf" -Encoding ascii
        $jarArgs=@('cfm',$path,"$build/manifest.mf")
    }
    & "$Jdk/bin/jar.exe" @jarArgs -C "$build/classes" . -C "$PSScriptRoot/../../../publishing" pocket-stack.png
    if ($LASTEXITCODE) { throw 'Packaging failed' }
}
if (!$CheckOnly) { Write-PocketArchive $release 'pocketstack.mixins.json' }
if ($Tests) {
    $drivers=(Get-ChildItem "$root/test/pocket" -Filter '*.java' -Recurse).FullName
    & "$Jdk/bin/javac.exe" '-J-XX:ActiveProcessorCount=3' --release 21 -proc:none -encoding UTF-8 -cp "$build/classes;$cp" -d "$build/classes" @drivers
    if ($LASTEXITCODE) { throw 'Test compilation failed' }
    Copy-Item -LiteralPath "$root/test/fixture.mixins.json" -Destination "$build/classes"
    if ($Loader -eq 'neoforge') {
        @('','[[mixins]]','config="fixture.mixins.json"') | Add-Content "$build/classes/META-INF/neoforge.mods.toml"
    }
    if (!$CheckOnly) { Write-PocketArchive "$cache/build/test-$Loader.jar" 'pocketstack.mixins.json,fixture.mixins.json' }
}
if ($CheckOnly) { Write-Output "Compiled $Loader in $build" } else { Write-Output $release }
