param([string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",
    [string]$Jdk='C:/Program Files/Java/jdk-21',[switch]$Test,[string]$NamedJar)
$ErrorActionPreference='Stop'
$root=$PSScriptRoot
if (!(Test-Path "$root/libraries/net/minecraftforge/forge/1.20.1-47.4.32/forge-1.20.1-47.4.32-client.jar")) {
    & "$root/prepare.ps1" -Install $Install -Jdk $Jdk
}
. "$root/classpath.ps1"
$build="$root/build"
$run="$build/$([Guid]::NewGuid().ToString('N'))"
$classes="$run/classes"
New-Item -ItemType Directory -Path $classes -Force | Out-Null
$tool="$root/tools/Remap.java"
$mapper=@("$Install/libraries/net/fabricmc/fabric-loader/0.19.5/fabric-loader-0.19.5.jar")
foreach ($a in 'asm','asm-analysis','asm-tree','asm-util','asm-commons') {
    $mapper+="$lib/org/ow2/asm/$a/9.9.1/$a-9.9.1.jar"
}
$names="$lib/de/oceanlabs/mcp/mcp_config/$mc/mcp_config-$mc-mappings-merged.txt"
$remap=@('-Xmx1400m','-XX:ActiveProcessorCount=4','-cp',($mapper -join ';'),$tool)
if (!$NamedJar) {
    $NamedJar="$build/named.jar"
    if (!(Test-Path -LiteralPath $NamedJar)) {
        & "$Jdk/bin/java.exe" @remap "$root/client.jar" "$run/named.jar" $names "$root/client.txt"
        if ($LASTEXITCODE) {throw 'Game remapping failed'}
        Move-Item -LiteralPath "$run/named.jar" -Destination $NamedJar
    }
}
$cp=@($NamedJar,"$lib/net/minecraftforge/forge/$fv/forge-$fv-universal.jar",
    "$lib/net/minecraftforge/javafmllanguage/$fv/javafmllanguage-$fv.jar",
    "$lib/net/minecraftforge/fmlcore/$fv/fmlcore-$fv.jar")+$paths
function Compile-Pocket([string[]]$Sources,[string]$Dest) {
    $files=foreach ($source in $Sources) {
        (Get-ChildItem -LiteralPath "$root/$source" -Recurse -Filter '*.java').FullName
    }
    & "$Jdk/bin/javac.exe" -proc:none -encoding UTF-8 --release 17 -cp ($cp -join ';') -d $Dest @files
    if ($LASTEXITCODE) {throw 'Compilation failed'}
}
function Write-PocketJar([string]$Name,[string]$Fixture) {
    $configs='pocketstack.mixins.json'
    $extra=@()
    if ($Fixture) {
        $configs+=',fixture.mixins.json'
        $extra=@('-C',$Fixture,'.','-C',"$root/test/resources",'.')
    }
    @('Manifest-Version: 1.0',"MixinConfigs: $configs",'') | Set-Content "$run/manifest.mf" -Encoding ascii
    & "$Jdk/bin/jar.exe" cfm "$run/$Name.jar" "$run/manifest.mf" -C $classes . -C "$root/resources" . -C "$PSScriptRoot/../../../publishing" pocket-stack.png @extra
    if ($LASTEXITCODE) {throw 'Packaging failed'}
    & "$Jdk/bin/java.exe" @remap "$run/$Name.jar" "$build/$Name.jar" $names "$root/client.txt" $NamedJar
    if ($LASTEXITCODE) {throw 'SRG remapping failed'}
}
Compile-Pocket @('src') $classes
Write-PocketJar 'pocket-stack-1.3.0-forge-1.20.1'
if ($Test) {
    $cp+=$classes
    Compile-Pocket @('test/pocket') "$run/survival"
    Write-PocketJar 'test-survival' "$run/survival"
    Compile-Pocket @('test/pocket/fixture','creative/pocket') "$run/creative"
    Write-PocketJar 'test-creative' "$run/creative"
}
