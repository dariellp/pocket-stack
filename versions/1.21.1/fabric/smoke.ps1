param([ValidateSet('survival','creative')][string]$Mode='survival',
      [string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",
      [string]$Jdk='C:/Program Files/Java/jdk-21',[int]$TimeoutSec=240)
$driver=if($Mode -eq 'creative'){'test-creative'}else{'test-only'}
$ErrorActionPreference='Stop'
$base = Get-Content -Raw -LiteralPath "$install/versions/1.21.1/1.21.1.json" | ConvertFrom-Json
$profile = Get-Content -Raw -LiteralPath "$install/versions/fabric-loader-0.19.5-1.21.1/fabric-loader-0.19.5-1.21.1.json" | ConvertFrom-Json
$sandbox = "$PSScriptRoot/runs/$([guid]::NewGuid().ToString('N'))"
New-Item -ItemType Directory -Path "$sandbox/mods","$sandbox/natives" | Out-Null
$version=(Get-Content "$PSScriptRoot/resources/fabric.mod.json" -Raw | ConvertFrom-Json).version
Copy-Item "$PSScriptRoot/build/pocket-stack-$version-fabric-1.21.1.jar","$PSScriptRoot/build/$driver.jar" "$sandbox/mods"
@('version:3955','tutorialStep:none','onboardAccessibility:false','pauseOnLostFocus:false','guiScale:2','renderDistance:4','simulationDistance:4','soundCategory_master:0.0','maxFps:60') | Set-Content "$sandbox/options.txt" -Encoding ascii
$paths = @()
foreach ($lib in $profile.libraries) {
    $group, $artifact, $version = $lib.name.Split(':')
    $path = "$install/libraries/$($group.Replace('.', '/'))/$artifact/$version/$artifact-$version.jar"
    if (Test-Path -LiteralPath $path) { $paths += $path }
}
foreach ($lib in $base.libraries) {
    $path = $lib.downloads.artifact.path
    if ($path -and (Test-Path -LiteralPath "$install/libraries/$path")) { $paths += "$install/libraries/$path" }
}
$paths += "$install/versions/1.21.1/1.21.1.jar"
$launch = @('-Xmx2G','-XX:ActiveProcessorCount=3','-Dpocketstack.disposable=true', "-Djava.library.path=$sandbox/natives",
    '-classpath', ($paths -join ';'), 'net.fabricmc.loader.impl.launch.knot.KnotClient',
    '--version', '1.21.1-quick-stack-test', '--gameDir', $sandbox, '--assetsDir', "$install/assets",
    '--assetIndex', '17', '--username', 'PocketTester',
    '--accessToken', '0', '--userType', 'legacy', '--versionType', 'Fabric', '--width', '1000', '--height', '620')
& "$PSScriptRoot/../invoke-smoke.ps1" -Jdk $Jdk -Sandbox $sandbox -Launch $launch -Mode $Mode -TimeoutSec $TimeoutSec
