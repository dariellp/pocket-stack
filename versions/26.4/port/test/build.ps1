param([Parameter(Mandatory)][ValidateSet('26.4','26.4.1')][string]$Game,
      [Parameter(Mandatory)][string]$Build, [Parameter(Mandatory)][string]$Classpath,
      [Parameter(Mandatory)][string]$Jdk)
$ErrorActionPreference="Stop"
$port=Split-Path $PSScriptRoot
$cp="$Build/classes;$Classpath"
if (!(Test-Path -LiteralPath "$Build/classes/pocket/Pocket.class")) { throw "Compile the $Game production classes first." }
$sources=(Get-ChildItem -LiteralPath "$PSScriptRoot/pocket" -Filter '*.java' -Recurse).FullName
$out="$Build/fixture"
New-Item -ItemType Directory -Force -Path $out | Out-Null
& "$Jdk/bin/javac.exe" --release 25 -proc:none -encoding UTF-8 -cp $cp -d $out $sources
if ($LASTEXITCODE) { throw "Test fixture compilation failed." }
& "$Jdk/bin/jar.exe" --create --file "$port/test-only-$Game.jar" -C $out . -C "$PSScriptRoot/resources" .
if ($LASTEXITCODE) { throw "Test fixture packaging failed." }
Write-Output "Created $port/test-only-$Game.jar"
