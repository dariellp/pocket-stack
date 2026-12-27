param([string]$Runtime=$PSScriptRoot)
$lib="$Runtime/libraries"
$mc='1.20.1-20230612.114412'
$fv='1.20.1-47.1.106'
$profile=Get-Content "$Runtime/version.json" -Raw | ConvertFrom-Json
$base=Get-Content "$Runtime/vanilla.json" -Raw | ConvertFrom-Json
$paths=@()
$ids=@{}
foreach ($entry in ($profile.libraries+$base.libraries)) {
    $file=$entry.downloads.artifact.path
    if (!$file -or $file -match 'natives-(macos|linux|windows-)|java-objc-bridge|:linux-|native-epoll') {continue}
    $group,$module,$release,$classifier=$entry.name.Split(':')
    $id="$group/$module/$classifier"
    if ($ids[$id]) { continue }
    $ids[$id]=$true
    if (!(Test-Path -LiteralPath "$lib/$file")) {throw "Missing $file. Run prepare.ps1 first."}
    $paths+="$lib/$file"
}

