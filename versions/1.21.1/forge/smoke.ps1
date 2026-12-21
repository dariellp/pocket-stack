param([string]$Assets = "$env:USERPROFILE/curseforge/minecraft/Install/assets", [string]$Install = "$env:USERPROFILE/curseforge/minecraft/Install",
      [string]$Jdk = 'C:/Program Files/Java/jdk-21')
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/classpath.ps1"
$sandbox = Join-Path $PSScriptRoot ("runs/" + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path "$sandbox/mods","$sandbox/natives" -Force | Out-Null
Copy-Item -LiteralPath "$PSScriptRoot/build/test-only.jar" -Destination "$sandbox/mods"
@('version:3955','tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false','guiScale:2',
  'renderDistance:4','simulationDistance:5','soundCategory_master:0.0','maxFps:60') |
    Set-Content "$sandbox/options.txt" -Encoding ascii
$jvmArgs = @('-Xmx3G','-Dpocketstack.disposable=true',"-Djava.library.path=$sandbox/natives")
foreach ($arg in $profile.arguments.jvm) {
    $jvmArgs += $arg.Replace('${version_name}', $profileName).Replace('${classpath_separator}', ';').Replace('${library_directory}', $lib)
}
$launch = $jvmArgs + @('-classpath', ($paths -join ';'), $profile.mainClass,
    '--version', $profileName, '--gameDir', $sandbox, '--assetsDir', $Assets,
    '--assetIndex', $base.assetIndex.id, '--username', 'PocketTester',
    '--accessToken', '0', '--userType', 'legacy', '--versionType', 'Forge', '--width', '1000', '--height', '620') + $profile.arguments.game
Write-Output "Running smoke test in $sandbox"
Push-Location -LiteralPath $sandbox
try {
    & "$Jdk/bin/java.exe" @launch *> "$sandbox/console.log"
    $exitCode = $LASTEXITCODE
    $checks = Select-String -LiteralPath "$sandbox/console.log" -Pattern '\[PocketSmoke\]'
    $checks | ForEach-Object { $_.Line }
    if ($exitCode -or !($checks | Where-Object { $_.Line -match 'PASS ALL' })) {
        Get-Content "$sandbox/console.log" -Tail 45
        throw "Test failed with exit code $exitCode. See $sandbox/console.log"
    }
} finally {
    Pop-Location
}
