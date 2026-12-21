param([string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",
    [string]$Jdk='C:/Program Files/Java/jdk-21',[string]$Shared="$PSScriptRoot/../v120/cache")
$ErrorActionPreference='Stop'
$ProgressPreference='SilentlyContinue'
$root=$PSScriptRoot
$lib="$root/libraries"
$mc='1.20.1-20230612.114412'
$fv='1.20.1-47.1.106'
function Test-PocketFile($path,$hash) {
    return ((Test-Path -LiteralPath $path -PathType Leaf) -and (Get-FileHash -LiteralPath $path -Algorithm SHA1).Hash -eq $hash)
}
function Get-PocketFile($target,$url,$hash,$sources=@()) {
    if (Test-PocketFile $target $hash) { return }
    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target)) | Out-Null
    foreach ($source in $sources) {
        if (Test-PocketFile $source $hash) {
            Copy-Item -LiteralPath $source -Destination $target
            return
        }
    }
    if ($url -notmatch '^https://(maven\.neoforged\.net|libraries\.minecraft\.net|piston-meta\.mojang\.com|piston-data\.mojang\.com)/') {throw "Unknown host for $url"}
    Write-Host "Fetching $([IO.Path]::GetFileName($target))"
    Invoke-WebRequest -Uri $url -OutFile "$target.download" -MaximumRetryCount 2 -RetryIntervalSec 1 -TimeoutSec 90
    if (!(Test-PocketFile "$target.download" $hash)) { throw "Failed checksum $target" }
    Move-Item -LiteralPath "$target.download" -Destination $target -Force
}
$versionId='7d22ec1fc932b4fcd0606ad7d076e47c31bb98c9'
Get-PocketFile "$root/vanilla.json" "https://piston-meta.mojang.com/v1/packages/$versionId/1.20.1.json" $versionId @("$Shared/version.json")
$base=Get-Content -Raw -LiteralPath "$root/vanilla.json" | ConvertFrom-Json
Get-PocketFile "$root/client.jar" $base.downloads.client.url $base.downloads.client.sha1 @("$Shared/client.jar")
Get-PocketFile "$root/client.txt" $base.downloads.client_mappings.url $base.downloads.client_mappings.sha1 @("$Shared/client.txt")
$installerUrl = "https://maven.neoforged.net/releases/net/neoforged/forge/$fv/forge-$fv-installer.jar"
$expectedSha256 = 'c1ea1c3be532c4444004efd7f9cc71e1590d010ff44845b93effba61e3bd1526'
if (!(Test-Path "$root/installer.jar")) {
    Invoke-WebRequest -Uri $installerUrl -OutFile "$root/installer.jar"
}
if ((Get-FileHash "$root/installer.jar" -Algorithm SHA256).Hash -ne $expectedSha256) { throw "Incorrect NeoForge installer SHA256" }
$archive=[System.IO.Compression.ZipFile]::OpenRead("$root/installer.jar")
$entries=@{}
try {
    foreach ($part in 'version','install_profile') {
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($archive.GetEntry("$part.json"),"$root/$part.json",$true)
    }
    [System.IO.Compression.ZipFileExtensions]::ExtractToFile($archive.GetEntry("data/client.lzma"),"$root/client.lzma",$true)
    $profile=Get-Content "$root/install_profile.json" -Raw | ConvertFrom-Json
    $version=Get-Content "$root/version.json" -Raw | ConvertFrom-Json
    foreach ($item in ($version.libraries+$profile.libraries+$base.libraries)) {
        $a=$item.downloads.artifact
        $path=$a.path
        if (!$path -or $path -match 'natives-(macos|linux|windows-)|java-objc-bridge|:linux-|native-epoll') {continue}
        $target="$lib/$path"
        $entries[$item.name]=$target
        if ($archive.GetEntry("maven/$path")) {
            [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target)) | Out-Null
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($archive.GetEntry("maven/$path"),$target,$true)
            if (!(Test-PocketFile $target $a.sha1)) { throw "Installer checksum failed $path" }
        } else {
            Get-PocketFile $target $a.url $a.sha1 @("$Install/libraries/$path","$Shared/libraries/$path","$PSScriptRoot/../forge120/libraries/$path")
        }
    }
} finally { $archive.Dispose() }
$client="$lib/net/minecraft/client/$mc/client-$mc"
$mapping="$lib/de/oceanlabs/mcp/mcp_config/$mc/mcp_config-$mc"
$vars=@{
    '{MINECRAFT_JAR}'="$root/client.jar"
    '{MAPPINGS}'="$mapping-mappings.txt"
    '{MOJMAPS}'="$root/client.txt"
    '{MERGED_MAPPINGS}'="$mapping-mappings-merged.txt"
    '{MC_SLIM}'="$client-slim.jar"
    '{MC_EXTRA}'="$client-extra.jar"
    '{MC_SRG}'="$client-srg.jar"
    '{PATCHED}'="$lib/net/neoforged/forge/$fv/forge-$fv-client.jar"
    '{BINPATCH}'="$root/client.lzma"
}
[IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($client)) | Out-Null
$step=0
foreach ($processor in $profile.processors) {
    if (($processor.sides -and $processor.sides -notcontains 'client') -or $processor.args -contains 'DOWNLOAD_MOJMAPS') {continue}
    $step++
    $cp=(@($processor.jar)+$processor.classpath | ForEach-Object { $entries[$_] }) -join ';'
    $jar=[System.IO.Compression.ZipFile]::OpenRead($entries[$processor.jar])
    try {
        $reader=[System.IO.StreamReader]::new($jar.GetEntry('META-INF/MANIFEST.MF').Open())
        if ($reader.ReadToEnd() -notmatch '(?m)^Main-Class: (\S+)') { throw 'Missing main class' }
        $main=$Matches[1]
        $reader.Dispose()
    } finally { $jar.Dispose() }
    $toolargs=$processor.args | ForEach-Object {
        if ($vars.ContainsKey($_)) {$vars[$_]} elseif ($_.StartsWith('[')) { $entries[$_.Trim('[',']')] } else { $_ }
    }
    Write-Host "Patching $step $main"
    Push-Location -LiteralPath $root
    try {
        & "$Jdk/bin/java.exe" '-Xmx1400m' '-XX:ActiveProcessorCount=3' "-Djava.io.tmpdir=$root" -cp $cp $main @toolargs > "$root/patch-$step.log" 2> "$root/patch-$step.err"
        if ($LASTEXITCODE) { throw "Patching failed. See patch-$step.log" }
    } finally { Pop-Location }
}
foreach ($file in 'MC_SLIM','MC_EXTRA','PATCHED') {
    if (!(Test-PocketFile $vars["{$file}"] ($profile.data."$($file)_SHA".client.Trim("'")))) {throw "Incorrect $file"}
}
Write-Host 'NeoForge 47.1.106 client ready'

