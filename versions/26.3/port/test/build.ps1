param([string]$Jdk="$env:USERPROFILE/curseforge/minecraft/Install/runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon")
$ErrorActionPreference="Stop"
$port=Split-Path $PSScriptRoot
$cp=("$port/classes;" + (Get-Content -LiteralPath "$port/cp.txt" -Raw).Trim())
if (!(Test-Path -LiteralPath "$port/classes/pocket/Pocket.class")) { throw "Compile the 26.3 production classes first." }
$sources=(Get-ChildItem -LiteralPath "$PSScriptRoot/pocket" -Filter '*.java' -Recurse).FullName
$out="$PSScriptRoot/classes"
New-Item -ItemType Directory -Force -Path $out | Out-Null
& "$Jdk/bin/javac.exe" --release 25 -proc:none -encoding UTF-8 -cp $cp -d $out $sources
if ($LASTEXITCODE) { throw "Test fixture compilation failed." }
& "$Jdk/bin/jar.exe" --create --file "$port/test-only.jar" -C $out . -C "$PSScriptRoot/resources" .
if ($LASTEXITCODE) { throw "Test fixture packaging failed." }
Write-Output "Created $port/test-only.jar"
