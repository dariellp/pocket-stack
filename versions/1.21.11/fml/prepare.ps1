param([string]$Jdk='C:/Program Files/Java/jdk-21',
    [string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",
    [string]$Shared="$PSScriptRoot/../v12111/cache",[switch]$Assets)
$ErrorActionPreference='Stop'
. "$PSScriptRoot/dependencies.ps1" -Install $Install -Shared $Shared -Assets:$Assets
foreach ($name in 'neo','forge') {
    $profile=Get-Content "$cache/$name-install_profile.json" -Raw | ConvertFrom-Json
    $entries=@{}
    foreach ($item in $profile.libraries) {
        $entries[$item.name]="$lib/$($item.downloads.artifact.path)"
    }
    $vars=@{
        '{MINECRAFT_JAR}'="$cache/client.jar"
        '{MOJMAPS}'=if ($name -eq 'forge') {"$cache/client.tsrg"} else {"$cache/client.txt"}
        '{MC_OFF}'="$cache/official.jar"
        '{PATCHED}'=if ($name -eq 'forge') {$patchedForge} else {$patchedNeo}
        '{BINPATCH}'="$cache/$name.lzma"
        '{SIDE}'='client'
        '{ROOT}'=$cache
    }
    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($vars['{PATCHED}'])) | Out-Null
    $step=0
    foreach ($processor in $profile.processors) {
        if ($processor.sides -and $processor.sides -notcontains 'client') {continue}
        if ($name -eq 'neo' -and $processor.args -contains 'DOWNLOAD_MOJMAPS') {continue}
        $step++
        $cp=(@($processor.jar)+$processor.classpath | ForEach-Object { $entries[$_] }) -join ';'
        $jar=[System.IO.Compression.ZipFile]::OpenRead($entries[$processor.jar])
        try {
            $reader=[System.IO.StreamReader]::new($jar.GetEntry('META-INF/MANIFEST.MF').Open())
            if ($reader.ReadToEnd() -notmatch '(?m)^Main-Class: (\S+)') { throw 'Missing main class' }
            $main=$Matches[1]
            $reader.Dispose()
        } finally { $jar.Dispose() }
        $toolargs=$processor.args | ForEach-Object {
            if ($vars.ContainsKey($_)) { $vars[$_] }
            elseif ($_.StartsWith('[')) { $entries[$_.Trim('[',']')] }
            else { $_.Replace('{ROOT}',$cache) }
        }
        $log="$cache/$name-patch-$step"
        Write-Host "Patching $name $step $main"
        Push-Location -LiteralPath $cache
        try {
            & "$Jdk/bin/java.exe" '-Xmx1300m' '-XX:ActiveProcessorCount=3' "-Djava.io.tmpdir=$cache" -cp $cp $main @toolargs > "$log.log" 2> "$log.err"
            if ($LASTEXITCODE) { throw "Patching failed. See $log.log and $log.err" }
        } finally { Pop-Location }
        if ($processor.outputs) {
            foreach ($output in $processor.outputs.PSObject.Properties) {
                $key=$output.Value.Trim('{','}')
                $hash=$profile.data.$key.client.Trim("'")
                if (!(Test-PocketFile $vars[$output.Name] $hash)) { throw "Incorrect patch output $($output.Name)" }
            }
        }
    }
    Get-FileHash -LiteralPath $vars['{PATCHED}'] | Format-List
}
