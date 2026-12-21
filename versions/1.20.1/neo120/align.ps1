$ErrorActionPreference='Stop'
$release=[IO.Compression.ZipFile]::OpenRead((Resolve-Path 'build/pocket-stack-1.2.0-forge-1.20.1.jar'))
try {
    foreach($m in 'survival','creative') {
        $test=[IO.Compression.ZipFile]::Open((Resolve-Path "build/test-$m.jar"),[IO.Compression.ZipArchiveMode]::Update)
        $n=0
        try {
            foreach ($entry in $release.Entries) {
                if (!$entry.FullName.EndsWith('.class')) { continue }
                $a=$entry.Open()
                $b=$test.GetEntry($entry.FullName).Open()
                try {
                    if ([Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($a)) -ne [Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($b))) {
                        "Aligning $m $($entry.FullName) with release"
                        $a.Dispose()
                        $a=$entry.Open()
                        $b.Position=0
                        $b.SetLength(0)
                        $a.CopyTo($b)
                    }
                    $n++
                } finally { $a.Dispose();$b.Dispose() }
            }
            "$m included $n release classes."
        } finally { $test.Dispose() }
    }
} finally { $release.Dispose() }

