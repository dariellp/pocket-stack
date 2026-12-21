param([Parameter(Mandatory)][ValidateSet('forge','neoforge')][string]$Loader,
    [Parameter(Mandatory)][ValidateSet('creative','survival')][string]$Mode,
    [string]$Jdk='C:/Program Files/Java/jdk-21',[int]$TimeoutSec=220)
$ErrorActionPreference='Stop'
. "$PSScriptRoot/paths.ps1"
$dir="$cache/runs/$Mode-$Loader-$([guid]::NewGuid().ToString('N').Substring(0,7))"
if (!(Test-Path "$cache/assets/indexes/29.json")) {throw 'Run ./dependencies.ps1 -Assets first'}
New-Item -ItemType Directory -Path "$dir/mods","$dir/natives" | Out-Null
Copy-Item -LiteralPath "$cache/build/test-$Loader.jar" -Destination "$dir/mods"
@('tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false','guiScale:2','renderDistance:4',
    'simulationDistance:5','soundCategory_master:0.0','maxFps:45','skipMultiplayerWarning:true') |
    Set-Content "$dir/options.txt" -Encoding ascii
$launch=@('-Xmx2G','-XX:ActiveProcessorCount=3','-Dpocketstack.disposable=true',"-Dpocketstack.mode=$Mode")+
    (& "$root/parameters.ps1" -Loader $Loader -GameDir $dir).Arguments
Write-Output "Testing $Loader $Mode in $dir"
$info=[Diagnostics.ProcessStartInfo]::new("$Jdk/bin/java.exe")
$info.WorkingDirectory=$dir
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
    $out.Result | Set-Content "$dir/client.log"
    $err.Result | Set-Content "$dir/error.log"
    Select-String -Path "$dir/client.log","$dir/error.log" -Pattern '\[Pocket|FAIL|NoSuch|Caused by:|Exception in thread|Mixin apply failed' | ForEach-Object Line
    if ($p.ExitCode -or $out.Result -notmatch '\[PocketSmoke\] PASS ALL') { throw "Failed $Mode client $($p.ExitCode)" }
} finally {
    if (!$p.HasExited) { $p.Kill(); $p.WaitForExit() }
    $p.Dispose()
}
