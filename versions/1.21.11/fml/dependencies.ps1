param([string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",
    [string]$Shared="$PSScriptRoot/../v12111/cache",[switch]$Assets)
$ErrorActionPreference='Stop'
$ProgressPreference='SilentlyContinue'
. "$PSScriptRoot/paths.ps1"
function Test-PocketFile($path,$hash) {
    if (![IO.File]::Exists($path)) {return $false}
    $stream=[IO.File]::OpenRead($path)
    try { return [Convert]::ToHexString([Security.Cryptography.SHA1]::HashData($stream)) -eq $hash }
    finally { $stream.Dispose() }
}
function Get-PocketFile($target,$url,$hash,$sources=@()) {
    if (Test-PocketFile $target $hash) { return }
    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target)) | Out-Null
    foreach ($candidate in $sources) {
        if (Test-PocketFile $candidate $hash) {
            [IO.File]::Copy($candidate,$target,$true)
            return
        }
    }
    if ($url -notmatch '^https://(maven\.neoforged\.net|maven\.minecraftforge\.net|libraries\.minecraft\.net|resources\.download\.minecraft\.net|piston-meta\.mojang\.com|piston-data\.mojang\.com)/') {throw "Unknown host for $url"}
    Write-Host "Fetching $([IO.Path]::GetFileName($target))"
    Invoke-WebRequest -Uri $url -OutFile "$target.download" -MaximumRetryCount 2 -RetryIntervalSec 1 -TimeoutSec 90
    if (!(Test-PocketFile "$target.download" $hash)) { throw "Failed checksum $target" }
    Move-Item -LiteralPath "$target.download" -Destination $target -Force
}
$versionId='4d5135cf09ae5cffc9af649d7a5ab24934ebca7b'
Get-PocketFile "$cache/vanilla.json" "https://piston-meta.mojang.com/v1/packages/$versionId/1.21.11.json" $versionId @("$Shared/version.json")
$base=Get-Content -Raw -LiteralPath "$cache/vanilla.json" | ConvertFrom-Json
Get-PocketFile "$cache/client.jar" $base.downloads.client.url $base.downloads.client.sha1 @("$Shared/client.jar")
Get-PocketFile "$cache/client.txt" $base.downloads.client_mappings.url $base.downloads.client_mappings.sha1 @("$Shared/client.txt")
Get-PocketFile "$cache/forge.jar" "https://maven.minecraftforge.net/net/minecraftforge/forge/$forge/forge-$forge-installer.jar" 'fb64edda26b4bb58b6d2aac5c874c23f78db17e3'
Get-PocketFile "$cache/neo.jar" "https://maven.neoforged.net/releases/net/neoforged/neoforge/$neo/neoforge-$neo-installer.jar" 'cbee85d1bfd39bec102e8ce181a9d1b27319eb54'
foreach ($name in 'neo','forge') {
    $archive=[System.IO.Compression.ZipFile]::OpenRead("$cache/$name.jar")
    try {
        foreach ($part in 'version','install_profile') {
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($archive.GetEntry("$part.json"),"$cache/$name-$part.json",$true)
        }
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($archive.GetEntry("data/client.lzma"),"$cache/$name.lzma",$true)
        $profile=Get-Content "$cache/$name-install_profile.json" -Raw | ConvertFrom-Json
        $version=Get-Content "$cache/$name-version.json" -Raw | ConvertFrom-Json
        $all=$version.libraries+$profile.libraries
        if ($name -eq 'neo') { $all+=$base.libraries }
        foreach ($item in $all) {
            $a=$item.downloads.artifact
            $path=$a.path
            if (!$path -or $path -match 'natives-(macos|linux|windows-)|java-objc-bridge|native-(epoll|kqueue)|-client.jar$') {continue}
            $target="$lib/$path"
            if ($archive.GetEntry("maven/$path")) {
                [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target)) | Out-Null
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($archive.GetEntry("maven/$path"),$target,$true)
                if (!(Test-PocketFile $target $a.sha1)) { throw "Installer checksum failed $path" }
            } else {
                Get-PocketFile $target $a.url $a.sha1 @("$Install/libraries/$path","$Shared/libraries/$path","$root/../../26.3/port/loaders/libraries/$path")
            }
        }
    } finally { $archive.Dispose() }
}
if ($Assets) {
    $indexFile="$cache/assets/indexes/$($base.assetIndex.id).json"
    Get-PocketFile $indexFile $base.assetIndex.url $base.assetIndex.sha1 @("$Shared/assets/indexes/$($base.assetIndex.id).json")
    $index=Get-Content $indexFile -Raw | ConvertFrom-Json -AsHashtable
    foreach ($asset in $index.objects.Values) {
        $hash=$asset.hash
        $key=$hash.Substring(0,2)+'/'+$hash
        Get-PocketFile "$cache/assets/objects/$key" "https://resources.download.minecraft.net/$key" $hash @("$Shared/assets/objects/$key","$Install/assets/objects/$key")
    }
}
