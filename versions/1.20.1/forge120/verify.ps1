param([string]$Jdk='C:/Program Files/Java/jdk-21',[switch]$Test)
$ErrorActionPreference='Stop'
. "$PSScriptRoot/classpath.ps1"
$cp=($paths | Where-Object {$_ -match '/org/ow2/asm/'}) -join ';'
$jars=@("$lib/net/minecraftforge/forge/$fv/forge-$fv-client.jar",
    "$lib/net/minecraft/client/$mc/client-$mc-srg.jar",
    "$lib/net/minecraftforge/forge/$fv/forge-$fv-universal.jar",
    "$lib/net/minecraftforge/javafmllanguage/$fv/javafmllanguage-$fv.jar",
    "$lib/net/minecraftforge/fmlcore/$fv/fmlcore-$fv.jar")+$paths
$targets=@('pocket-stack-1.2.0-forge-1.20.1')
if ($Test) { $targets+=@('test-survival','test-creative') }
foreach ($name in $targets) {
    & "$Jdk/bin/java.exe" '-Xmx512m' '-XX:ActiveProcessorCount=2' -cp $cp "$PSScriptRoot/tools/Verify.java" "$PSScriptRoot/build/$name.jar" @jars
    if ($LASTEXITCODE) {throw "Static verification failed in $name"}
}
