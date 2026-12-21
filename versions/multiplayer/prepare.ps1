param([ValidateSet('1.20.1','1.21.11')][string]$Game,[ValidateSet('fabric','forge','neoforge')][string]$Loader,
 [Parameter(Mandatory)][string]$LegacyRoot,[string]$Jdk='C:/Program Files/Java/jdk-21')
$ErrorActionPreference='Stop'
$baseDir=[IO.Path]::GetFullPath("$PSScriptRoot/../..")
$short=if($Game -eq '1.20.1'){'120'}else{'12111'}
$fab="$LegacyRoot/v$short"
$forgeDir="$LegacyRoot/forge120"
$dest="$baseDir/work/guest-$Game-$Loader"
New-Item -ItemType Directory -Path "$dest/classes" -Force | Out-Null
Copy-Item "$PSScriptRoot/Smoke$short.java.in" "$dest/Smoke.java" -Force
$runtime=if($short -eq '120'){17}else{21}
if($Loader -eq 'fabric' -or $short -eq '120'){
 . "$fab/dependencies.ps1"
 $gameJar="$cache/named.jar"
 $cp=(@($gameJar)+$loaderLibs+$gameLibs) -join ';'
 $name="pocket-stack-1.2.0-fabric-$Game"
 $r=Get-ChildItem "$fab/build" -Directory | Where-Object {Test-Path "$($_.FullName)/$name/pocket/Pocket.class"}|Sort-Object LastWriteTime -Descending|Select-Object -First 1
 if(!$r){throw 'No named Fabric build found'}
 $cp+=";$($r.FullName)/$name"
 $tool="$fab/tools/Remap.java"
 $mapper=$loaderLibs
 $names="$cache/intermediary.jar"
 $mapping="$cache/client.txt"
 if($Loader -ne 'fabric'){
  $tool="$forgeDir/tools/Remap.java"
  $lib="$forgeDir/libraries"
  $mapper=@("$Install/libraries/net/fabricmc/fabric-loader/0.19.5/fabric-loader-0.19.5.jar")
  foreach($a in 'asm','asm-analysis','asm-tree','asm-util','asm-commons'){$mapper+="$lib/org/ow2/asm/$a/9.9.1/$a-9.9.1.jar"}
  $mc='1.20.1-20230612.114412'
  $names="$lib/de/oceanlabs/mcp/mcp_config/$mc/mcp_config-$mc-mappings-merged.txt"
  $mapping="$forgeDir/client.txt"
  $test="$baseDir/work/neo120/build/test-survival.jar"
 }else{
  $test=if($short -eq '120'){"$fab/build/test-survival.jar"}else{"$fab/build/test-only.jar"}
 }
}else{
 $test="$baseDir/work/newloaders/build/test-$Loader.jar"
 $cp=(& "$baseDir/versions/1.21.11/fml/parameters.ps1" -Loader $Loader).Classpath+";$test"
}
& "$Jdk/bin/javac.exe" --release $runtime -proc:none -encoding UTF-8 -cp $cp -d "$dest/classes" "$dest/Smoke.java"
if($LASTEXITCODE){throw 'Compilation failed'}
if($tool){
 & "$Jdk/bin/jar.exe" cf "$dest/named.jar" -C "$dest/classes" .
 if($LASTEXITCODE){throw 'Unable to pack fixture'}
 & "$Jdk/bin/java.exe" '-XX:ActiveProcessorCount=3' -cp ($mapper -join ';') $tool "$dest/named.jar" "$dest/runtime.jar" $names $mapping $gameJar
 if($LASTEXITCODE){throw 'Remap failed'}
 [IO.Compression.ZipFile]::ExtractToDirectory("$dest/runtime.jar","$dest/classes",$true)
}
Copy-Item $test "$dest/guest.jar" -Force
& "$Jdk/bin/jar.exe" uf "$dest/guest.jar" -C "$dest/classes" pocket
if($LASTEXITCODE){throw 'Packing failed'}
Write-Output "Built $Game $Loader test driver"
