param([ValidateSet('26.4','26.4.1')][string]$Game='26.4.1',[string]$Install="$env:USERPROFILE/curseforge/minecraft/Install")
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$Java = "$Install/runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon/bin/java.exe"
$vanilla = "$Install/versions/$Game/$Game.jar"
. "$PSScriptRoot/versions.ps1"
$root = "$PSScriptRoot/cache/$Game"
New-Item -ItemType Directory -Force $root | Out-Null
$lib = "$root/libraries"
function Confirm-Artifact($path,$hash,$type='SHA1') {
    return ((Test-Path -LiteralPath $path -PathType Leaf) -and ((Get-FileHash -LiteralPath $path -Algorithm $type).Hash -eq $hash))
}
if (!(Confirm-Artifact $vanilla $clientHash)) { throw "Wrong Minecraft $Game base" }
foreach ($name in 'neo','forge') {
    $installer = "$root/$name.jar"
    if ($name -eq 'neo') {
        $url="https://maven.neoforged.net/releases/net/neoforged/neoforge/$neoVersion/neoforge-$neoVersion-installer.jar"
        $algorithm='SHA256'
        $hash=$neoHash
        $patched="$lib/net/neoforged/minecraft-client-patched/$neoVersion/minecraft-client-patched-$neoVersion.jar"
    } else {
        $url="https://maven.minecraftforge.net/net/minecraftforge/forge/$forgeVersion/forge-$forgeVersion-installer.jar"
        $algorithm='SHA1'
        $hash=$forgeHash
        $patched="$lib/net/minecraftforge/forge/$forgeVersion/forge-$forgeVersion-client.jar"
    }
    if (!(Confirm-Artifact $installer $hash $algorithm)) {
        Invoke-WebRequest -Uri $url -OutFile $installer
        if (!(Confirm-Artifact $installer $hash $algorithm)) { throw "$name checksum failed" }
    }
    $archive=[System.IO.Compression.ZipFile]::OpenRead($installer)
    try {
        foreach ($part in 'version','install_profile') {
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($archive.GetEntry("$part.json"),"$root/$name-$part.json",$true)
        }
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($archive.GetEntry("data/client.lzma"),"$root/$name.lzma",$true)
        $profile=Get-Content "$root/$name-install_profile.json" -Raw | ConvertFrom-Json
        $version=Get-Content "$root/$name-version.json" -Raw | ConvertFrom-Json
        $processor=$profile.processors[-1]
        $tools=@($processor.jar)+$processor.classpath
        $entries=@{}
        foreach ($library in ($version.libraries + $profile.libraries)) {
            if ($library.name -in $tools -or $library.name -in $version.libraries.name -or $library.name -match '^net.neoforged:neoforge:') {
                if ($library.name -notmatch '^net.minecraftforge:forge:.*:client$') { $entries[$library.name]=$library.downloads.artifact }
            }
        }
        foreach ($artifact in $entries.Values) {
            $path=$artifact.path
            $target="$lib/$path"
            if (Confirm-Artifact $target $artifact.sha1) { continue }
            New-Item -ItemType Directory -Path (Split-Path -Path $target -Parent) -Force | Out-Null
            if (Confirm-Artifact "$Install/libraries/$path" $artifact.sha1) {
                Copy-Item -LiteralPath "$Install/libraries/$path" -Destination $target
            } elseif ($archive.GetEntry("maven/$path")) {
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($archive.GetEntry("maven/$path"),$target,$true)
            } elseif ($artifact.url -match '^https://(maven\.neoforged\.net|maven\.minecraftforge\.net|libraries\.minecraft\.net)/') {
                Write-Host "Fetching $path"
                Invoke-WebRequest -Uri $artifact.url -OutFile $target -MaximumRetryCount 2 -RetryIntervalSec 1 -TimeoutSec 40
            } else { throw "Unexpected URL $($artifact.url)" }
            if (!(Confirm-Artifact $target $artifact.sha1)) { throw "Dependency checksum failed for $path" }
        }
    } finally { $archive.Dispose() }
    New-Item -ItemType Directory -Path (Split-Path -Path $patched -Parent) -Force | Out-Null
    $toolJar="$lib/$($entries[$processor.jar].path)"
    $toolArchive=[System.IO.Compression.ZipFile]::OpenRead($toolJar)
    try {
        $reader=[System.IO.StreamReader]::new($toolArchive.GetEntry('META-INF/MANIFEST.MF').Open())
        if ($reader.ReadToEnd() -notmatch '(?m)^Main-Class: (\S+)') { throw 'Missing main class' }
        $main=$Matches[1]
        $reader.Dispose()
    } finally { $toolArchive.Dispose() }
    $cp=($tools | ForEach-Object { "$lib/$($entries[$_].path)" }) -join ';'
    $toolargs=$processor.args | ForEach-Object { $_.Replace('{MINECRAFT_JAR}',$vanilla).Replace('{ROOT}',$root).Replace('{BINPATCH}',"$root/$name.lzma").Replace('{PATCHED}',$patched) }
    Push-Location -LiteralPath $root
    try {
        & $Java "-Djava.io.tmpdir=$root" -cp $cp $main @toolargs *> "$root/$name-patch.log"
        if ($LASTEXITCODE -ne 0) { throw "Patching failed. See $name-patch.log" }
    } finally { Pop-Location }
    if ($name -eq 'forge' -and !(Confirm-Artifact $patched ($version.libraries | Where-Object name -like '*:client').downloads.artifact.sha1)) { throw 'Forge patched JAR does not match the expected hash' }
    Get-FileHash -LiteralPath $patched | Format-List
}
