# Resolve the installed launcher manifests without downloading or modifying anything.
$lib = (Resolve-Path -LiteralPath "$Install/libraries").Path
$base = Get-Content -Raw -LiteralPath "$Install/versions/1.21.1/1.21.1.json" | ConvertFrom-Json
$profileName = 'neoforge-21.1.251'
$profile = Get-Content -Raw -LiteralPath "$Install/versions/$profileName/$profileName.json" | ConvertFrom-Json
$version = '1.21.1-20240808.144430'
$neo = "$lib/net/neoforged/neoforge/21.1.251/$profileName"
$game = "$lib/net/minecraft/client/$version/client-$version"
$paths = @()
$seen = @{}
foreach ($entry in @($profile.libraries) + @($base.libraries)) {
    $parts = $entry.name.Split(':')
    $id = $parts[0] + ':' + $parts[1] + ':' + $parts[3]
    if ($seen[$id]) { continue }
    $file = $entry.downloads.artifact.path
    if (!$file) { continue }
    if ($entry.rules -and !($entry.rules | Where-Object { $_.action -eq 'allow' -and (!$_.os.name -or $_.os.name -eq 'windows') })) { continue }
    if ($file -match 'natives-' -and $file -notmatch 'natives-windows\.jar$') { continue }
    $path = "$lib/$file"
    if (!(Test-Path -LiteralPath $path)) { throw "Missing launcher dependency $path" }
    $seen[$id] = $true
    $paths += $path
}
$jarName = 'pocket-stack-1.3.0-neoforge-1.21.1'
