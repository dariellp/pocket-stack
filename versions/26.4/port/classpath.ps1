param([string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",[string]$Version="26.4.1",[string]$Fabric="0.20.1")
$ErrorActionPreference="Stop"
$v="$Install/versions"
$profileName="fabric-loader-$Fabric-$Version"
$profile=Get-Content "$v/$profileName/$profileName.json" -Raw | ConvertFrom-Json
$base=Get-Content "$v/$Version/$Version.json" -Raw | ConvertFrom-Json
$paths=@()
foreach ($library in $profile.libraries) {
    $group,$artifact,$ver=$library.name.Split(':')
    $path="$Install/libraries/$($group.Replace('.', '/'))/$artifact/$ver/$artifact-$ver.jar"
    if(!(Test-Path -LiteralPath $path)){throw "Missing $path"}
    $paths+=$path
}
foreach($library in $base.libraries){
    $file=$library.downloads.artifact.path
    if($file -and (Test-Path -LiteralPath "$Install/libraries/$file") -and $file -notmatch 'natives-(linux|macos|windows-x86|windows-arm64)'){$paths+="$Install/libraries/$file"}
}
if(!(Test-Path "$v/$Version/$Version.jar")){throw "Missing $Version client JAR"}
$paths+="$v/$Version/$Version.jar"
$cp=$paths -join ';'

