# Resolve the installed launcher manifests without downloading or modifying anything.
$lib = (Resolve-Path -LiteralPath "$Install/libraries").Path
$base = Get-Content -Raw -LiteralPath "$Install/versions/1.21.1/1.21.1.json" | ConvertFrom-Json
$profileName = '1.21.1-forge-52.1.0'
$profile = Get-Content -Raw -LiteralPath "$Install/versions/$profileName/$profileName.json" | ConvertFrom-Json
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
$jarName = 'pocket-stack-1.2.0-forge-1.21.1'
