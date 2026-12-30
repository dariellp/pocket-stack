# PowerShell 7. Prepare each port's documented dependencies first.
# -Tests compiles disposable fixtures. No Minecraft process starts here.
# -PackageOnly checks previously compiled binaries, including source freshness.
# -NoIcon writes an independent icon-free distribution in outputs/no-icon.
[CmdletBinding()]
param(
    [switch]$DeepFreeze,
    [string]$Install264="$env:USERPROFILE/curseforge/minecraft/Install",
    [switch]$Tests,
    [switch]$PackageOnly,
    [switch]$NoIcon,
    [string]$Forge1211Install,
    [string]$Python='python'
)
$ErrorActionPreference='Stop'
if($Tests -and $PackageOnly) { throw 'Choose either -Tests or -PackageOnly.' }
& $Python -c 'import tomllib'
if ($LASTEXITCODE) {throw 'Set -Python to a Python 3.11 or newer executable.'}
$versions="$PSScriptRoot/versions"
if($DeepFreeze -and !$PackageOnly){
    foreach($game in '26.4','26.4.1'){
        foreach($loader in 'fabric','forge','neoforge'){
            & "$versions/26.4/port/build.ps1" -Game $game -Loader $loader -Install $Install264 -Tests:$Tests
        }
    }
}elseif(!$PackageOnly){
    foreach($loader in 'fabric','forge','neoforge') {
        & "$versions/26.3/port/build.ps1" -Loader $loader -Tests:$Tests
        $args1211=@{}
        if ($loader -eq 'forge' -and $Forge1211Install) {
            $args1211.Install=(Resolve-Path -LiteralPath $Forge1211Install).Path
        }
        & "$versions/1.21.1/$loader/build.ps1" -Test:$Tests @args1211
        if ($loader -eq 'fabric') {
            & "$versions/1.21.11/v12111/build.ps1" -Test:$Tests
        } else {
            & "$versions/1.21.11/fml/build.ps1" -Loader $loader -Tests:$Tests
        }
    }
    & "$versions/1.20.1/v120/build.ps1" -Test:$Tests
    & "$versions/1.20.1/forge120/build.ps1" -Test:$Tests
    if ($Tests) {
        # Forge remaps each test independently. Align it to the production bytecode
        # before running either loader or copying drivers to the early NeoForge runtime.
        Push-Location -LiteralPath "$versions/1.20.1/forge120"
        try { & "$versions/1.20.1/neo120/align.ps1" } finally { Pop-Location }
        $neo="$PSScriptRoot/work/neo120"
        New-Item -ItemType Directory -Force "$neo/build" | Out-Null
        $tag=(Get-Content "$versions/1.20.1/v120/resources/fabric.mod.json" -Raw | ConvertFrom-Json).version
        foreach ($jar in "pocket-stack-$tag-forge-1.20.1.jar",'test-creative.jar','test-survival.jar') {
            Copy-Item -LiteralPath "$versions/1.20.1/forge120/build/$jar" -Destination "$neo/build"
        }
    }
}
$options=@()
if ($DeepFreeze) { $options+='--deep-freeze' }
if ($NoIcon) { $options+='--no-icon' }
& $Python "$PSScriptRoot/publishing/check_release.py" @options
if ($LASTEXITCODE) {throw 'Package checks failed. Do not distribute these builds.'}
