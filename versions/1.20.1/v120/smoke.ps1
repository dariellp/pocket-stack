param([string]$Install = "$env:USERPROFILE/curseforge/minecraft/Install",
      [string]$Jdk = 'C:/Program Files/Java/jdk-21',
      [ValidateRange(90,900)][int]$TimeoutSec = 360,
      [ValidateSet('survival','creative','both')][string]$Mode = 'both')
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/dependencies.ps1" -Install $Install -Assets
$paths = $loaderLibs + $gameLibs + @("$cache/client.jar")
$intermediary = "$cache/client-intermediary.jar"
if (!(Test-Path -LiteralPath $intermediary)) {
    & "$Jdk/bin/java.exe" '-Xmx1400m' '-XX:ActiveProcessorCount=3' -cp ($loaderLibs -join ';') "$PSScriptRoot/tools/Remap.java" "$cache/client.jar" "$cache/runtime.new.jar" "$cache/intermediary.jar" "$cache/client.txt" --runtime
    if ($LASTEXITCODE) { throw 'Runtime remap failed' }
    Move-Item -LiteralPath "$cache/runtime.new.jar" -Destination $intermediary -Force
}
$modes = if ($Mode -eq 'both') { 'survival','creative' } else { $Mode }
foreach ($test in $modes) {
    $sandbox = Join-Path $PSScriptRoot ("runs/$test-" + [Guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Path "$sandbox/mods","$sandbox/natives" -Force | Out-Null
    $mapped = "$sandbox/.fabric/remappedJars/minecraft-1.20.1-0.19.5"
    New-Item -ItemType Directory -Path $mapped -Force | Out-Null
    Copy-Item -LiteralPath $intermediary -Destination $mapped
    Copy-Item -LiteralPath "$PSScriptRoot/build/pocket-stack-1.2.0-fabric-1.20.1.jar","$PSScriptRoot/build/test-$test.jar" -Destination "$sandbox/mods"
    @('version:3465','tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false','guiScale:2',
      'renderDistance:4','simulationDistance:5','soundCategory_master:0.0','maxFps:60') |
        Set-Content "$sandbox/options.txt" -Encoding ascii
    $launch = @('-Xmx2G','-XX:ActiveProcessorCount=3','-Dpocketstack.disposable=true',"-Djava.library.path=$sandbox/natives",
        '-classpath', ($paths -join ';'), 'net.fabricmc.loader.impl.launch.knot.KnotClient',
        '--version', '1.20.1-fabric-test', '--gameDir', $sandbox, '--assetsDir', "$cache/assets",
        '--assetIndex', '5', '--username', 'PocketTester',
        '--accessToken', '0', '--userType', 'legacy', '--versionType', 'Fabric', '--width', '1000', '--height', '620')
    Write-Output "Running $test smoke test in $sandbox"
    $info = [Diagnostics.ProcessStartInfo]::new("$Jdk/bin/java.exe")
    $info.WorkingDirectory = $sandbox
    $info.UseShellExecute = $false
    $info.CreateNoWindow = $true
    $info.RedirectStandardOutput = $info.RedirectStandardError = $true
    foreach ($arg in $launch) { $info.ArgumentList.Add($arg) }
    $process = [Diagnostics.Process]::Start($info)
    try {
        $stdout = $process.StandardOutput.ReadToEndAsync()
        $stderr = $process.StandardError.ReadToEndAsync()
        if (!$process.WaitForExit($TimeoutSec * 1000)) {
            $process.Kill()
            $process.WaitForExit()
        }
        $exitCode = $process.ExitCode
        [IO.File]::WriteAllText("$sandbox/console.log", $stdout.Result + $stderr.Result)
        $checks = Select-String -LiteralPath "$sandbox/console.log" -Pattern '\[PocketSmoke\]'
        $checks | ForEach-Object { $_.Line }
        if ($exitCode -or !($checks | Where-Object { $_.Line -match 'PASS ALL' })) {
            Get-Content "$sandbox/console.log" -Tail 35
            throw "Test failed with exit code $exitCode. See $sandbox/console.log"
        }
    } finally {
        $process.Dispose()
    }
}
