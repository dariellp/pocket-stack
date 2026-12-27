# Run only disposable smoke clients. Never touch a play profile.
param([string]$Jdk,[string]$Sandbox,[string[]]$Launch,[string]$Mode,[int]$TimeoutSec)
$ErrorActionPreference='Stop'
if($Launch -notcontains '-Dpocketstack.disposable=true' -or $Launch -notcontains $Sandbox){
    throw "Missing disposable game target"
}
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
