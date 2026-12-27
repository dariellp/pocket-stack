param([ValidateSet('survival','creative')][string]$Mode='survival',
      [string]$Jdk='C:/Program Files/Java/jdk-21',
      [string]$Assets="$PSScriptRoot/../v120/cache/assets",[int]$TimeoutSec=220,
      [string]$Runtime=$PSScriptRoot)
$ErrorActionPreference='Stop'
if(!$PSBoundParameters.ContainsKey('Runtime') -and !(Test-Path "$Runtime/version.json")){
    $Runtime="$PSScriptRoot/../../../work/neo120"
}
$root=(Resolve-Path -LiteralPath $Runtime).Path
. "$PSScriptRoot/classpath.ps1" -Runtime $root
if (!(Test-Path -LiteralPath "$Assets/indexes/5.json")) { throw 'Use -Assets to supply an asset directory for Minecraft 1.20.1' }
$Assets=(Resolve-Path -LiteralPath $Assets).Path
$sandbox="$root/runs/$Mode-$([Guid]::NewGuid().ToString('N').Substring(0,7))"
New-Item -ItemType Directory -Path "$sandbox/mods","$sandbox/natives" -Force | Out-Null
Copy-Item -LiteralPath "$root/build/test-$Mode.jar" -Destination "$sandbox/mods"
@('version:3465','tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false','guiScale:2',
  'renderDistance:4','simulationDistance:5','soundCategory_master:0.0','maxFps:45','skipMultiplayerWarning:true') |
    Set-Content "$sandbox/options.txt" -Encoding ascii
$jvmArgs=@('-Xmx2G','-XX:ActiveProcessorCount=3','-Dpocketstack.disposable=true',"-Djava.library.path=$sandbox/natives",
    "-Djna.tmpdir=$sandbox/natives","-Dorg.lwjgl.system.SharedLibraryExtractPath=$sandbox/natives")
foreach ($arg in $profile.arguments.jvm) {
    $jvmArgs+=$arg.Replace('$'+'{version_name}', $profile.id).Replace('$'+'{classpath_separator}', ';').Replace('$'+'{library_directory}', $lib)
}
$launch=$jvmArgs+@('-classpath', ($paths -join ';'), $profile.mainClass,
    '--version', $profile.id, '--gameDir', $sandbox, '--assetsDir', $Assets,
    '--assetIndex', $base.assetIndex.id, '--username', 'PocketTester',
    '--accessToken', '0', '--userType', 'legacy', '--versionType', 'NeoForge', '--width', '1000', '--height', '620')+$profile.arguments.game
Write-Output "Running $Mode smoke test in $sandbox"
$info=[Diagnostics.ProcessStartInfo]::new("$Jdk/bin/java.exe")
$info.WorkingDirectory=$sandbox
$info.UseShellExecute=$false
$info.CreateNoWindow=$true
$info.RedirectStandardOutput=$true
$info.RedirectStandardError=$true
foreach ($arg in $launch) { $info.ArgumentList.Add($arg) }
$p=[Diagnostics.Process]::Start($info)
try {
    $out=$p.StandardOutput.ReadToEndAsync()
    $err=$p.StandardError.ReadToEndAsync()
    if (!$p.WaitForExit($TimeoutSec*1000)) { $p.Kill(); $p.WaitForExit() }
    $out.Result | Set-Content "$sandbox/client.log"
    $err.Result | Set-Content "$sandbox/error.log"
    Select-String -Path "$sandbox/client.log","$sandbox/error.log" -Pattern '\[Pocket|FAIL|NoSuch|Caused by:|Exception in thread|Mixin apply failed' | ForEach-Object Line
    if ($p.ExitCode -or $out.Result -notmatch '\[PocketSmoke\] PASS ALL') { throw "Failed $Mode client $($p.ExitCode)" }
} finally {
    if (!$p.HasExited) { $p.Kill(); $p.WaitForExit() }
    $p.Dispose()
}

