param([ValidateSet('26.4','26.4.1')][string]$Game='26.4.1',[Parameter(Mandatory)][ValidateSet('neo','neoforge','forge')][string]$Loader,
      [string]$GameDir, [string]$Install="$env:USERPROFILE/curseforge/minecraft/Install")
$ErrorActionPreference='Stop'
$name=if ($Loader -eq 'forge') { 'forge' } else { 'neo' }
if (!$GameDir) { $GameDir="$PSScriptRoot/test-$name" }
$GameDir=$ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($GameDir)
. "$PSScriptRoot/versions.ps1"
$root="$PSScriptRoot/cache/$Game"
$lib="$root/libraries"
$Java="$Install/runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon/bin/java.exe"
$version=Get-Content -Raw -LiteralPath "$root/$name-version.json" | ConvertFrom-Json
$base=Get-Content -Raw -LiteralPath "$Install/versions/$Game/$Game.json" | ConvertFrom-Json
$paths=@()
$ids=@{}
foreach ($source in @($version,$base)) {
    $folder=if ($source.id -eq $base.id) { "$Install/libraries" } else { $lib }
    foreach ($entry in $source.libraries) {
        $group,$module,$release,$classifier=$entry.name.Split(':')
        if ($classifier -and ($classifier -match '^(natives-|linux-|osx-)' -and $classifier -ne 'natives-windows')) { continue }
        if ($entry.name -eq 'ca.weblite:java-objc-bridge:1.1') { continue }
        $id="$group/$module/$classifier"
        if ($ids[$id]) { continue }
        $ids[$id]=$true
        $paths+="$folder/$($entry.downloads.artifact.path)"
    }
}
$compile=$paths
if ($name -eq 'neo') {
    # The production locator reads these two files from libraryDirectory at startup.
    $compile=@("$lib/net/neoforged/minecraft-client-patched/$neoVersion/minecraft-client-patched-$neoVersion.jar",
        "$lib/net/neoforged/neoforge/$neoVersion/neoforge-$neoVersion-universal.jar")+$paths
}
foreach ($file in $compile) { if (!(Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing $file. Run prepare.ps1 first." } }
$runtime=$paths -join ';'
$jvm=@('--enable-native-access=ALL-UNNAMED','--add-exports','java.base/jdk.internal.misc=ALL-UNNAMED',
    "-Djava.library.path=$GameDir/natives/java","-Djna.tmpdir=$GameDir/natives/jna",
    "-Dorg.lwjgl.system.SharedLibraryExtractPath=$GameDir/natives/lwjgl","-Dio.netty.native.workdir=$GameDir/natives/netty")
foreach ($arg in $version.arguments.jvm) { $jvm+=$arg.Replace('$'+'{library_directory}',$lib) }
$launchArgs=@('--version',$version.id,'--gameDir',$GameDir,'--assetsDir',"$Install/assets",'--assetIndex',$base.assetIndex.id,
    '--username','PocketTester','--accessToken','0','--versionType',$name,'--width','1000','--height','620')+$version.arguments.game
[pscustomobject]@{
    Java=$Java
    Main=$version.mainClass
    Classpath=($compile -join ';')
    RuntimeClasspath=$runtime
    ProfileName=$version.id
    Extra=$version.arguments.game
    Jvm=$jvm
    Game=$launchArgs
    Arguments=(@('-Xmx3G')+$jvm+@('-cp',$runtime,$version.mainClass)+$launchArgs)
}
