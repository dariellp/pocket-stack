param([ValidateSet('survival','creative')][string]$Mode='survival',
      [string]$Assets = "$env:USERPROFILE/curseforge/minecraft/Install/assets", [string]$Install = "$env:USERPROFILE/curseforge/minecraft/Install",
      [string]$Jdk = 'C:/Program Files/Java/jdk-21',[int]$TimeoutSec=240)
$driver=if($Mode -eq 'creative'){'test-creative'}else{'test-only'}
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/classpath.ps1"
$sandbox = Join-Path $PSScriptRoot ("runs/" + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path "$sandbox/mods","$sandbox/natives" -Force | Out-Null
Copy-Item -LiteralPath "$PSScriptRoot/build/$driver.jar" -Destination "$sandbox/mods"
@('version:3955','tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false','guiScale:2',
  'renderDistance:4','simulationDistance:5','soundCategory_master:0.0','maxFps:60') |
    Set-Content "$sandbox/options.txt" -Encoding ascii
$jvmArgs = @('-Xmx3G','-XX:ActiveProcessorCount=3','-Dpocketstack.disposable=true',"-Djava.library.path=$sandbox/natives")
foreach ($arg in $profile.arguments.jvm) {
    $jvmArgs += $arg.Replace('${version_name}', $profileName).Replace('${classpath_separator}', ';').Replace('${library_directory}', $lib)
}
$launch = $jvmArgs + @('-classpath', ($paths -join ';'), $profile.mainClass,
    '--version', $profileName, '--gameDir', $sandbox, '--assetsDir', $Assets,
    '--assetIndex', $base.assetIndex.id, '--username', 'PocketTester',
    '--accessToken', '0', '--userType', 'legacy', '--versionType', 'Forge', '--width', '1000', '--height', '620') + $profile.arguments.game
& "$PSScriptRoot/../invoke-smoke.ps1" -Jdk $Jdk -Sandbox $sandbox -Launch $launch -Mode $Mode -TimeoutSec $TimeoutSec
