# PowerShell 7. Build with ./build-release.ps1 -Tests first. Each run owns disposable directories.
[CmdletBinding()]
param(
    [ValidateSet('26.4.1','26.4','26.3','1.21.11','1.21.1','1.20.1')][string[]]$Game=@('26.3'),
    [ValidateSet('fabric','forge','neoforge')][string[]]$Loader=@('fabric'),
    [ValidateSet('survival','creative','shared')][string[]]$Mode=@('survival'),
    [ValidateRange(100,500)][int]$DelayMs=300,
    [string]$ServerJar,
    [string]$Install264="$env:USERPROFILE/curseforge/minecraft/Install",
    [switch]$AcceptEula,
    [string]$Forge1211Install="$env:USERPROFILE/curseforge/minecraft/Install"
)
$ErrorActionPreference='Stop'
if($Mode -contains 'shared' -and (!$AcceptEula -or $Game.Count -ne 1 -or $Game[0] -notin '26.3','26.4','26.4.1')){
    throw 'Shared tests require a single 26.x version, its server JAR and explicit -AcceptEula.'
}
if(!$ServerJar){$ServerJar="$PSScriptRoot/work/guest26-server.jar"}
$report=New-Item -ItemType Directory -Path "$PSScriptRoot/work/qa-$([guid]::NewGuid().ToString('N').Substring(0,8))"
Write-Output "Logs $($report.FullName)"
$failures=0
foreach($v in $Game){foreach($l in $Loader){foreach($m in $Mode){
    $key="$v-$l-$m"
    $dir="$PSScriptRoot/versions/$v"
    $argMap=@{Mode=$m}
    switch($v){
        {$_ -in '26.4','26.4.1'} {
            $scriptFile="$PSScriptRoot/versions/26.4/port/run.ps1"
            $argMap=@{Game=$v;Loader=$l;Install=$Install264;Mode=$m}
            if($m -eq 'shared'){
                $scriptFile="$PSScriptRoot/versions/26.4/port/guest.ps1"
                $argMap=@{Game=$v;Loader=$l;Install=$Install264;Shared=$true;DelayMs=$DelayMs;AcceptEula=$true}
                if($PSBoundParameters.ContainsKey('ServerJar')){$argMap.Jar=$ServerJar}
            }
        }
        '26.3' {
            $scriptFile="$dir/port/run.ps1"
            $argMap.Loader=$l
            if($m -eq 'shared'){
                $scriptFile="$dir/port/guest.ps1"
                $argMap=@{Loader=$l; Shared=$true; DelayMs=$DelayMs; Jar=$ServerJar; AcceptEula=$true}
            }
        }
        '1.21.11' {
            $sub=if($l -eq 'fabric'){'v12111'}else{'fml'}
            $scriptFile="$dir/$sub/run.ps1"
            $argMap.Loader=$l
        }
        '1.21.1' {
            $scriptFile="$dir/$l/smoke.ps1"
            if($l -eq 'forge'){$argMap.Install=$Forge1211Install}
        }
        '1.20.1' {
            $sub=@{fabric='v120';forge='forge120';neoforge='neo120'}[$l]
            $scriptFile="$dir/$sub/smoke.ps1"
            if($l -eq 'neoforge'){$argMap.Runtime="$PSScriptRoot/work/neo120"}
        }
    }
    $log="$($report.FullName)/$key.log"
    $started=Get-Date
    try {
        & $scriptFile @argMap *> $log
        $result=Get-Content -LiteralPath $log -Raw
        if(!$result -or $result -notmatch 'PASS ALL'){throw 'Final success marker missing'}
        if($m -eq 'shared' -and ($result -notmatch 'PASS concurrent access' -or $result -notmatch 'PASS server stopped, port \d+ closed')){
            throw 'Missing two-client or shutdown evidence'
        }
        $status='PASS'
    } catch {
        $status='FAIL'
        $failures++
        Add-Content -LiteralPath $log -Value "$_ $($_.ScriptStackTrace)"
    }
    $duration=[int]((Get-Date)-$started).TotalSeconds
    [pscustomobject]@{Game=$v;Loader=$l;Mode=$m;Result=$status;Seconds=$duration;Log=$log} |
        Export-Csv -LiteralPath "$($report.FullName)/results.csv" -Append
    Write-Output "$key $status ($duration s)"
}}}
if($failures){throw "$failures test(s) failed. Check $($report.FullName)"}
