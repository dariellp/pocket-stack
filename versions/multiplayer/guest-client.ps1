param([string]$Game,[string]$LegacyRoot,[string]$Loader,[string]$Dir,[string]$Player,[int]$Port)
$ErrorActionPreference='Stop'
$bin='C:/Program Files/Java/jdk-21/bin'
$baseDir=[IO.Path]::GetFullPath("$PSScriptRoot/../..")
if($Port -lt 1024 -or $Player -notmatch '^PS[a-f0-9]{12}$'){throw 'Invalid local test settings'}
New-Item -ItemType Directory "$dir/mods","$dir/natives" | Out-Null
@('tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false','guiScale:2','renderDistance:4','simulationDistance:5','soundCategory_master:0.0','maxFps:45','skipMultiplayerWarning:true') | Set-Content "$dir/options.txt" -Encoding ascii
$binary=if($Game -eq '1.20.1' -and $Loader -eq 'neoforge'){'forge'}else{$Loader}
$release="$baseDir/outputs/$Game/pocket-stack-1.2.0-$binary-$Game.jar"
$guest="$baseDir/work/guest-$Game-$binary/guest.jar"
$hash=(Get-FileHash $release).Hash.ToLower()
if((Get-Content "$baseDir/publishing/SHA256SUMS.txt") -notcontains "$hash  $([IO.Path]::GetFileName($release))"){throw "Unknown release"}
Copy-Item $guest "$dir/mods/guest.jar"
$jvm=@('-Xmx2G','-XX:ActiveProcessorCount=3','-Dpocketstack.disposable=true','-Dpocketstack.mode=guest')
if($Loader -eq 'fabric'){
 $fab=if($Game -eq '1.20.1'){"$LegacyRoot/v120"}else{"$LegacyRoot/v12111"}
 . "$fab/dependencies.ps1"
 $mapped="$dir/.fabric/remappedJars/minecraft-$Game-0.19.5"
 New-Item -ItemType Directory -Path $mapped -Force | Out-Null
 Copy-Item "$cache/client-intermediary.jar" $mapped
 Copy-Item $release "$dir/mods"
 $cp=($loaderLibs+$gameLibs+@("$cache/client.jar")) -join ';'
 $launch=$jvm+@('-classpath',$cp,'net.fabricmc.loader.impl.launch.knot.KnotClient','--version',"fabric-loader-0.19.5-$Game",'--gameDir',$dir,'--assetsDir',"$cache/assets",'--assetIndex',$v.assetIndex.id,'--username',$Player,'--accessToken','0','--versionType',$Loader,'--width','1000','--height','620')
}else{
 # Fail before client launch if any production class differs from the distributed file.
 $z=[IO.Compression.ZipFile]::OpenRead($release)
 $f=[IO.Compression.ZipFile]::OpenRead("$dir/mods/guest.jar")
 try{
  foreach($entry in $z.Entries){
   if(!$entry.FullName.EndsWith('.class')){continue}
   $a=$entry.Open()
   $b=$f.GetEntry($entry.FullName).Open()
   try{
    if([Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($a)) -ne [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($b))){throw "Class mismatch $($entry.FullName)"}
   }finally{$a.Dispose();$b.Dispose()}
  }
 }finally{$z.Dispose();$f.Dispose()}
 if($Game -eq '1.21.11'){
  $launch=$jvm+(& "$baseDir/versions/1.21.11/fml/parameters.ps1" -Loader $Loader -GameDir $dir).Arguments
  $launch[$launch.IndexOf('--username')+1]=$Player
 }else{
  $root=if($Loader -eq 'forge'){"$LegacyRoot/forge120"}else{"$baseDir/work/neo120"}
  . "$root/classpath.ps1"
  $Assets="$LegacyRoot/v120/cache/assets"
  $sandbox=$dir
  $jvmArgs=@('-Xmx2G','-XX:ActiveProcessorCount=3','-Dpocketstack.disposable=true',"-Djava.library.path=$sandbox/natives",
    "-Djna.tmpdir=$sandbox/natives","-Dorg.lwjgl.system.SharedLibraryExtractPath=$sandbox/natives")
foreach ($arg in $profile.arguments.jvm) {
    $jvmArgs+=$arg.Replace('$'+'{version_name}', $profile.id).Replace('$'+'{classpath_separator}', ';').Replace('$'+'{library_directory}', $lib)
}
$launch=$jvmArgs+@('-classpath', ($paths -join ';'), $profile.mainClass,
    '--version', $profile.id, '--gameDir', $sandbox, '--assetsDir', $Assets,
    '--assetIndex', $base.assetIndex.id, '--username', $Player,
    '--accessToken', '0', '--userType', 'legacy', '--versionType', $Loader, '--width', '1000', '--height', '620')+$profile.arguments.game

 }
}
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
