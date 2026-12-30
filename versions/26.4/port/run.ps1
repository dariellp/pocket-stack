param([ValidateSet('26.4','26.4.1')][string]$Game='26.4.1',[string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",[string]$Mode='creative',[string]$Loader='fabric',[int]$TimeoutSec=200,
      [string]$ModMenuJar,[string]$FabricApiJar,[ValidateSet(2,3)][int]$GuiScale=2)
$ErrorActionPreference='Stop'
$w=$PSScriptRoot
if($Loader -eq 'fabric'){ . "$w/classpath.ps1" -Version $Game -Install $Install }
else { $base=Get-Content "$Install/versions/$Game/$Game.json" -Raw | ConvertFrom-Json }
$bin="$Install/runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon/bin"
$dir="$w/runs/$Game-$Mode-$Loader-$([guid]::NewGuid().ToString('N').Substring(0,7))"
New-Item -ItemType Directory "$dir/mods" | Out-Null
Write-Output $dir
@('tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false',"guiScale:$GuiScale",'renderDistance:4','simulationDistance:5','soundCategory_master:0.0','maxFps:45','skipMultiplayerWarning:true') | Set-Content "$dir/options.txt" -Encoding ascii
$jvm=@('-Xmx3G','-Dpocketstack.disposable=true',"-Dpocketstack.mode=$Mode",'--enable-native-access=ALL-UNNAMED')
$extra=@()
if($Loader -eq 'fabric'){
 Copy-Item "$w/pocket-stack-1.3.1-$Loader-$Game.jar" "$dir/mods"
 Copy-Item "$w/test-only-$Game.jar" "$dir/mods"
 if($ModMenuJar){
    if(!$FabricApiJar){throw 'Supply both Mod Menu and Fabric API JARs.'}
    Copy-Item -LiteralPath $ModMenuJar,$FabricApiJar -Destination "$dir/mods"
    $jvm+='-Dpocketstack.testModMenu=true'
 }
 $main=$profile.mainClass
}else{
 . "$w/other.ps1"
}
$size=if($GuiScale -eq 3){@('1218','768')}else{@('1000','620')}
$launch=$jvm+@('-classpath',$cp,$main,'--version',$profileName,'--gameDir',$dir,'--assetsDir',"$Install/assets",'--assetIndex',$base.assetIndex.id,'--username','PocketTester','--accessToken','0','--versionType',$Loader,'--width',$size[0],'--height',$size[1])+$extra
function Invoke-PocketClient([string]$pass){
$info=[Diagnostics.ProcessStartInfo]::new("$bin/java.exe")
$info.WorkingDirectory=$dir
$info.UseShellExecute=$false
$info.CreateNoWindow=$true
$info.RedirectStandardOutput=$true
$info.RedirectStandardError=$true
$info.ArgumentList.Add("-Dpocketstack.pass=$pass")
foreach($arg in $launch){$info.ArgumentList.Add($arg)}
if($pass -eq 'restore'){
 $info.ArgumentList.Add('--quickPlaySingleplayer')
 $info.ArgumentList.Add('Pocket-A')
}
$p=[Diagnostics.Process]::Start($info)
$out=$p.StandardOutput.ReadToEndAsync()
$err=$p.StandardError.ReadToEndAsync()
if(!$p.WaitForExit($TimeoutSec*1000)){$p.Kill();$p.WaitForExit()}
$out.Result | Set-Content "$dir/${pass}client.log"
$err.Result | Set-Content "$dir/${pass}error.log"
Select-String -Path "$dir/${pass}client.log","$dir/${pass}error.log" -Pattern '\[Pocket|FAIL|NoSuch|Caused by:|Exception in thread|Mixin apply failed' | ForEach-Object Line | Select-Object -Last 12
if($p.ExitCode -ne 0 -or $out.Result -notmatch '\[PocketSmoke\] PASS ALL'){throw "Failed $Mode client $($p.ExitCode)"}
}
if($Mode -eq 'persistence'){
 foreach($pass in 'seed','isolated','restore'){Invoke-PocketClient $pass}
}else{Invoke-PocketClient ''}

