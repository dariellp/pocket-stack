param([Parameter(Mandatory)][ValidateSet('neoforge','forge')][string]$Loader,[string]$GameDir)
$ErrorActionPreference='Stop'
. "$PSScriptRoot/paths.ps1"
$name=if ($Loader -eq 'forge') { 'forge' } else { 'neo' }
$version=Get-Content -Raw -LiteralPath "$cache/$name-version.json" | ConvertFrom-Json
$base=Get-Content -Raw -LiteralPath "$cache/vanilla.json" | ConvertFrom-Json
$paths=@()
$ids=@{}
foreach ($entry in ($version.libraries+$base.libraries)) {
    $path=$entry.downloads.artifact.path
    if (!$path -or $path -match 'natives-(macos|linux|windows-)|java-objc-bridge|native-(epoll|kqueue)') { continue }
    $group,$module,$release,$classifier=$entry.name.Split(':')
    $id="$group/$module/$classifier"
    if ($ids[$id]) { continue }
    $ids[$id]=$true
    $paths+="$lib/$path"
}
$compile=$paths
if ($name -eq 'neo') {
    $compile=@($patchedNeo,"$lib/net/neoforged/neoforge/$neo/neoforge-$neo-universal.jar")+$paths
}
foreach ($file in $compile) { if (!(Test-Path -LiteralPath $file -PathType Leaf)) { throw "Missing $file. Run prepare.ps1 first." } }
$jvm=@('--enable-native-access=ALL-UNNAMED')
foreach ($arg in $version.arguments.jvm) { $jvm+=$arg.Replace('$'+'{library_directory}',$lib) }
if ($GameDir) {
    $jvm+=@("-Djava.library.path=$GameDir/natives/java","-Djna.tmpdir=$GameDir/natives/jna",
        "-Dorg.lwjgl.system.SharedLibraryExtractPath=$GameDir/natives/lwjgl","-Dio.netty.native.workdir=$GameDir/natives/netty")
}
$game=@('--version',$version.id,'--gameDir',$GameDir,'--assetsDir',"$cache/assets",'--assetIndex',$base.assetIndex.id,
    '--username','PocketTester','--accessToken','0','--versionType',$name,'--width','1000','--height','620')+$version.arguments.game
[pscustomobject]@{
    Classpath=($compile -join ';')
    Arguments=$jvm+@('-cp',($paths -join ';'),$version.mainClass)+$game
}
