# Download game artifacts from their vendor and reuse the local CurseForge cache when available.
param([string]$Install = "$env:USERPROFILE/curseforge/minecraft/Install", [switch]$Assets)
$ErrorActionPreference = 'Stop'
$cache = "$PSScriptRoot/cache"
$lib = "$Install/libraries"
function Get-PocketDependency([string]$Target, [string]$Url, [string]$Sha1) {
    if ([IO.File]::Exists($Target) -and (Get-FileHash -LiteralPath $Target -Algorithm SHA1).Hash -eq $Sha1) { return }
    if ($Url -notmatch '^https://(piston-meta\.mojang\.com|piston-data\.mojang\.com|libraries\.minecraft\.net|resources\.download\.minecraft\.net|maven\.fabricmc\.net)/') {
        throw "Unknown artifact host for $Url"
    }
    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($Target)) | Out-Null
    Invoke-WebRequest -Uri $Url -OutFile "$Target.download" -MaximumRetryCount 3
    if ((Get-FileHash -LiteralPath "$Target.download" -Algorithm SHA1).Hash -ne $Sha1) { throw "Integrity check failed for $Target" }
    Move-Item -LiteralPath "$Target.download" -Destination $Target -Force
}
$versionId = '4d5135cf09ae5cffc9af649d7a5ab24934ebca7b'
Get-PocketDependency "$cache/version.json" "https://piston-meta.mojang.com/v1/packages/$versionId/1.21.11.json" $versionId
$v = Get-Content -Raw -LiteralPath "$cache/version.json" | ConvertFrom-Json
Get-PocketDependency "$cache/client.jar" $v.downloads.client.url $v.downloads.client.sha1
Get-PocketDependency "$cache/client.txt" $v.downloads.client_mappings.url $v.downloads.client_mappings.sha1
Get-PocketDependency "$cache/intermediary.jar" 'https://maven.fabricmc.net/net/fabricmc/intermediary/1.21.11/intermediary-1.21.11.jar' 'f1e2033afc8b637150c223b2bfd352d37544bc96'
$loaderLibs = @("$lib/net/fabricmc/fabric-loader/0.19.5/fabric-loader-0.19.5.jar",
    "$lib/net/fabricmc/sponge-mixin/0.17.4+mixin.0.8.7/sponge-mixin-0.17.4+mixin.0.8.7.jar", "$cache/intermediary.jar")
foreach ($a in @('asm', 'asm-analysis', 'asm-tree', 'asm-util', 'asm-commons')) {
    $loaderLibs += "$lib/org/ow2/asm/$a/9.10.1/$a-9.10.1.jar"
}
foreach ($path in $loaderLibs) {
    if (![IO.File]::Exists($path)) { throw "Missing Fabric library $path" }
}
$gameLibs = @()
foreach ($entry in $v.libraries) {
    $a = $entry.downloads.artifact
    if (!$a.path -or $a.path -match 'natives-(macos|linux|windows-)|java-objc-bridge|:linux-|native-epoll') { continue }
    $path = "$lib/$($a.path)"
    if (![IO.File]::Exists($path) -or (Get-FileHash -LiteralPath $path -Algorithm SHA1).Hash -ne $a.sha1) {
        $path = "$cache/libraries/$($a.path)"
        Get-PocketDependency $path $a.url $a.sha1
    }
    $gameLibs += $path
}
if ($Assets) {
    Get-PocketDependency "$cache/assets/indexes/$($v.assetIndex.id).json" $v.assetIndex.url $v.assetIndex.sha1
    $index = Get-Content "$cache/assets/indexes/$($v.assetIndex.id).json" -Raw | ConvertFrom-Json -AsHashtable
    foreach ($asset in $index.objects.Values) {
        $hash = $asset.hash
        $key = $hash.Substring(0,2) + '/' + $hash
        $src = "$Install/assets/objects/$key"
        $dst = "$cache/assets/objects/$key"
        if ([IO.File]::Exists($dst) -and [IO.FileInfo]::new($dst).Length -eq $asset.size) { continue }
        if ([IO.File]::Exists($src) -and [IO.FileInfo]::new($src).Length -eq $asset.size) {
            [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($dst)) | Out-Null
            [IO.File]::Copy($src, $dst, $true)
        } else {
            Get-PocketDependency $dst "https://resources.download.minecraft.net/$key" $hash
        }
    }
}

