param([string]$Mode='creative',[string]$Loader='fabric',[int]$TimeoutSec=200)
$ErrorActionPreference='Stop'
$w=$PSScriptRoot
. "$w/dependencies.ps1" -Assets
$base=$v
$cp=($loaderLibs+$gameLibs+@("$cache/client.jar")) -join ';'
$profileName="fabric-loader-0.19.5-1.21.11"
$bin="C:/Program Files/Java/jdk-21/bin"
$dir="$w/runs/$Mode-$Loader-$([guid]::NewGuid().ToString('N').Substring(0,7))"
New-Item -ItemType Directory "$dir/mods" | Out-Null
Write-Output $dir
@('tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false','guiScale:2','renderDistance:4','simulationDistance:5','soundCategory_master:0.0','maxFps:45','skipMultiplayerWarning:true') | Set-Content "$dir/options.txt" -Encoding ascii
$jvm=@('-Xmx2304m','-XX:ActiveProcessorCount=4','-Dpocketstack.disposable=true',"-Dpocketstack.mode=$Mode",'--enable-native-access=ALL-UNNAMED')
$extra=@()
if($Loader -eq 'fabric'){
 if (Test-Path "$cache/client-intermediary.jar") {
  $mapped="$dir/.fabric/remappedJars/minecraft-1.21.11-0.19.5"
  New-Item -ItemType Directory -Path $mapped -Force | Out-Null
  Copy-Item "$cache/client-intermediary.jar" $mapped
 }
 Copy-Item "$w/build/pocket-stack-1.3.0-$Loader-1.21.11.jar" "$dir/mods"
 Copy-Item "$w/build/test-only.jar" "$dir/mods"
 $main="net.fabricmc.loader.impl.launch.knot.KnotClient"
}else{
 . "$w/other.ps1"
}
$launch=$jvm+@('-classpath',$cp,$main,'--version',$profileName,'--gameDir',$dir,'--assetsDir',"$cache/assets",'--assetIndex',$base.assetIndex.id,'--username','PocketTester','--accessToken','0','--versionType',$Loader,'--width','1000','--height','620')+$extra
$info=[Diagnostics.ProcessStartInfo]::new("$bin/java.exe")
$info.WorkingDirectory=$dir
$info.UseShellExecute=$false
$info.CreateNoWindow=$true
$info.RedirectStandardOutput=$true
$info.RedirectStandardError=$true
foreach($arg in $launch){$info.ArgumentList.Add($arg)}
$p=[Diagnostics.Process]::Start($info)
$out=$p.StandardOutput.ReadToEndAsync()
$err=$p.StandardError.ReadToEndAsync()
if(!$p.WaitForExit($TimeoutSec*1000)){$p.Kill();$p.WaitForExit()}
$out.Result | Set-Content "$dir/client.log"
$err.Result | Set-Content "$dir/error.log"
Select-String -Path "$dir/client.log","$dir/error.log" -Pattern '\[Pocket|FAIL|NoSuch|Caused by:|Exception in thread|Mixin apply failed' | ForEach-Object Line | Select-Object -Last 12
if($p.ExitCode -ne 0 -or $out.Result -notmatch '\[PocketSmoke\] PASS ALL'){throw "Failed $Mode client $($p.ExitCode)"}



