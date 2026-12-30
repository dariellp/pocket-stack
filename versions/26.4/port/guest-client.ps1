param([ValidateSet('26.4','26.4.1')][string]$Game='26.4.1',[string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",[string]$Loader,[string]$Dir,[string]$Player,[int]$Port,[switch]$Shared,[switch]$Peer,[int]$DelayMs=300)
$Mode="guest"
$ErrorActionPreference='Stop'
$w=$PSScriptRoot
if($Loader -eq 'fabric'){ . "$w/classpath.ps1" -Version $Game -Install $Install }
else { $base=Get-Content "$Install/versions/$Game/$Game.json" -Raw | ConvertFrom-Json }
$bin="$Install/runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon/bin"
if($Port -lt 1024){throw "Invalid server port"}
New-Item -ItemType Directory "$dir/mods" | Out-Null

@('tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false','guiScale:2','renderDistance:4','simulationDistance:5','soundCategory_master:0.0','maxFps:45','skipMultiplayerWarning:true') | Set-Content "$dir/options.txt" -Encoding ascii
$jvm=@('-Xmx3G','-Dpocketstack.disposable=true',"-Dpocketstack.mode=$Mode",'--enable-native-access=ALL-UNNAMED')
$extra=@()
if($Loader -eq 'fabric'){
 Copy-Item "$w/pocket-stack-1.3.1-$Loader-$Game.jar" "$dir/mods"
 Copy-Item "$w/test-only-$Game.jar" "$dir/mods"
 $main=$profile.mainClass
}else{
 . "$w/other.ps1"
}
if($Shared){$jvm += @('-Dpocketstack.shared=true','-XX:ActiveProcessorCount=3',"-Dpocketstack.delay=$DelayMs")}
if($Peer){$jvm += '-Dpocketstack.peer=true'}
$launch=$jvm+@('-classpath',$cp,$main,'--version',$profileName,'--gameDir',$dir,'--assetsDir',"$Install/assets",'--assetIndex',$base.assetIndex.id,'--username',$Player,'--accessToken','0','--versionType',$Loader,'--width','1000','--height','620')+$extra
$launch+=@("--quickPlayMultiplayer","127.0.0.1:$Port")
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
[pscustomobject]@{Process=$p;Stdout=$out;Stderr=$err}
