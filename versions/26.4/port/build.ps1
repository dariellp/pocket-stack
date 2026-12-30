param([ValidateSet('26.4','26.4.1')][string]$Game='26.4.1',[ValidateSet('forge','neoforge','fabric')][string]$Loader='fabric',[string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",[switch]$Tests)
$ErrorActionPreference='Stop'
$w=$PSScriptRoot
$bin="$Install/runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon/bin"
$build="$w/build/$Game-$Loader-$([guid]::NewGuid().ToString('N').Substring(0,8))"
$release="$w/pocket-stack-1.3.1-$Loader-$Game.jar"
New-Item -ItemType Directory -Force "$build/classes" | Out-Null
$files=(Get-ChildItem "$w/src" -Recurse -Filter *.java).FullName
Copy-Item "$w/resources/assets" "$build/classes" -Recurse
$mixin=Get-Content "$w/resources/pocketstack.mixins.json" -Raw | ConvertFrom-Json
if($Loader -eq 'fabric'){
 . "$w/classpath.ps1" -Install $Install -Version $Game
 $files += "$w/../../modmenu/PocketMenu.java"
 (Get-Content "$w/resources/fabric.mod.json" -Raw).Replace('@GAME@',$Game) | Set-Content "$build/classes/fabric.mod.json" -Encoding utf8NoBOM
}else{
 $cp=(& "$w/loaders/parameters.ps1" -Loader $Loader -Install $Install -Game $Game).Classpath
 $files=@($files | Where-Object {$_ -notlike '*\Keys.java'})+@("$w/$Loader/pocket/PocketStackMod.java")
 $mixin.client=@($mixin.client | Where-Object {$_ -ne 'Keys'})
 $forgeMajor=if($Game -eq '26.4'){67}else{68}
 $neoSeries=if($Game -eq '26.4'){'26.4.0'}else{'26.4.1'}
 New-Item -ItemType Directory "$build/classes/META-INF" | Out-Null
 $toml=Get-Item "$w/$Loader/resources/META-INF/*mods.toml"
 (Get-Content $toml -Raw).Replace('@GAME@',$Game).Replace('@FORGE@',"$forgeMajor").Replace('@NEXT@',"$($forgeMajor+1)").Replace('@NEO@',$neoSeries) | Set-Content "$build/classes/META-INF/$($toml.Name)" -Encoding utf8NoBOM
}
if($Loader -eq 'forge'){$mixin.compatibilityLevel='JAVA_21'}
$mixin | ConvertTo-Json -Depth 6 | Set-Content "$build/classes/pocketstack.mixins.json" -Encoding utf8NoBOM
$level=if($Loader -eq 'forge'){21}else{25}
if($Loader -eq 'forge'){Copy-Item "$w/forge/resources/pack.mcmeta" "$build/classes"}
& "$bin/javac.exe" --release $level -implicit:none -sourcepath "$w/../../modmenu/api" -proc:none -encoding UTF-8 -cp $cp -d "$build/classes" $files
if($LASTEXITCODE){throw 'Compile failed'}
function Write-PocketArchive($path,$configs) {
 $jarArgs=@('cf',$path)
 if($Loader -eq 'forge'){
    @('Manifest-Version: 1.0',"MixinConfigs: $configs",'') | Set-Content "$build/manifest.mf" -Encoding ascii
    $jarArgs=@('cfm',$path,"$build/manifest.mf")
 }
 & "$bin/jar.exe" @jarArgs -C "$build/classes" . -C "$PSScriptRoot/../../../publishing" pocket-stack.png
 if($LASTEXITCODE){throw 'Packaging failed'}
}
Write-PocketArchive $release 'pocketstack.mixins.json'
if($Tests -and $Loader -ne 'fabric'){
 $drivers=(Get-ChildItem "$w/test/pocket" -Filter '*.java' -Recurse).FullName
 & "$bin/javac.exe" --release $level -proc:none -encoding UTF-8 -cp "$build/classes;$cp" -d "$build/classes" $drivers
 if($LASTEXITCODE){throw 'Test compile failed'}
 $fixture=Get-Content "$w/test/resources/fixture.mixins.json" -Raw
 if($Loader -eq 'forge'){$fixture=$fixture.Replace("JAVA_25","JAVA_21")}
 $fixture | Set-Content "$build/classes/fixture.mixins.json"
 if($Loader -eq 'neoforge'){
   @('','[[mixins]]','config="fixture.mixins.json"') | Add-Content "$build/classes/META-INF/neoforge.mods.toml"
 }
 Write-PocketArchive "$w/test-$Loader-$Game.jar" 'pocketstack.mixins.json,fixture.mixins.json'
}
if($Loader -eq 'fabric' -and $Tests){
 & "$w/test/build.ps1" -Jdk "$bin/.." -Game $Game -Build $build -Classpath $cp
}
Write-Output $release
