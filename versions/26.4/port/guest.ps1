param([ValidateSet('26.4','26.4.1')][string]$Game='26.4.1',[string]$Install="$env:USERPROFILE/curseforge/minecraft/Install",[ValidateSet('fabric','neoforge','forge')][string]$Loader='fabric', [switch]$AcceptEula, [switch]$Shared, [ValidateRange(100,500)][int]$DelayMs=300, [string]$Jar="$PSScriptRoot/../../../work/server-$Game.jar")
$ErrorActionPreference='Stop'
if(!$AcceptEula){throw "Read and accept the Minecraft EULA before running this test."}
$jar=(Resolve-Path -LiteralPath $Jar).Path
. "$PSScriptRoot/loaders/versions.ps1"
if((Get-FileHash $jar -Algorithm SHA1).Hash -ne $serverHash){throw 'Unexpected server jar'}
$token=[guid]::NewGuid().ToString('N')
$name="PS"+$token.Substring(0,12)
$players=@($name)
if($Shared){
 $peerName="PS"+[guid]::NewGuid().ToString('N').Substring(0,12)
 $players+=$peerName
}
$run="$PSScriptRoot/runs/$Game-guest-$Loader-"+$token.Substring(12,7)
$server=(New-Item -ItemType Directory -Path "$run/server").FullName
$clientDir=(New-Item -ItemType Directory -Path "$run/client").FullName
if($Shared){$peerDir=(New-Item -ItemType Directory -Path "$run/peer").FullName}
$log="$server/logs/latest.log"
$loop=[Net.IPAddress]::Loopback
$probe=[Net.Sockets.TcpListener]::new($loop,0)
try{
 $probe.Start()
 $port=$probe.LocalEndpoint.Port
}finally{$probe.Stop()}
# Java's nameUUIDFromBytes convention for local offline Minecraft profiles.
$allowed=foreach($nick in $players){
$bytes=[Security.Cryptography.MD5]::HashData([Text.Encoding]::UTF8.GetBytes("OfflinePlayer:$nick"))
$bytes[6]=($bytes[6] -band 15) -bor 48
$bytes[8]=($bytes[8] -band 63) -bor 128
$id=[Guid]::Parse([Convert]::ToHexString($bytes)).ToString()
@{name=$nick;uuid=$id}
}
ConvertTo-Json -InputObject @($allowed) | Set-Content "$server/whitelist.json" -Encoding ascii
'[]' | Set-Content "$server/ops.json" -Encoding ascii
'eula=true' | Set-Content "$server/eula.txt" -Encoding ascii
@("server-ip=127.0.0.1","server-port=$port","max-players=$($players.Count)","white-list=true","enforce-whitelist=true",
  "management-server-enabled=false","management-server-host=127.0.0.1","enable-query=false","enable-rcon=false","enable-jmx-monitoring=false","enable-status=false","enable-command-block=false",
  "online-mode=false","enforce-secure-profile=false","prevent-proxy-connections=true","log-ips=false","use-native-transport=false",
  "level-type=minecraft:flat","generate-structures=false","level-seed=3366","difficulty=peaceful","gamemode=survival",
  "spawn-protection=0","spawn-animals=false","spawn-monsters=false","spawn-npcs=false","view-distance=4","simulation-distance=5",
  "network-compression-threshold=256","player-idle-timeout=5","pvp=false","allow-nether=false") | Set-Content "$server/server.properties" -Encoding ascii
$start=[Diagnostics.ProcessStartInfo]::new("$Install/runtime/java-runtime-epsilon/windows-x64/java-runtime-epsilon/bin/java.exe")
$start.WorkingDirectory=$server
$start.UseShellExecute=$false
$start.CreateNoWindow=$true
$start.RedirectStandardInput=$true
$start.RedirectStandardOutput=$true
$start.RedirectStandardError=$true
foreach($arg in @('-Xmx1400m','-XX:ActiveProcessorCount=4','-Djava.net.preferIPv4Stack=true','-jar',$jar,'nogui')){$start.ArgumentList.Add($arg)}
$client=$null
$peer=$null
$sv=$null
function Record-Check([string]$msg){
 $msg | Add-Content "$run/checks.log"
 Write-Output $msg
}
function Send-TestCommand([string]$command){
 $sv.StandardInput.WriteLine($command)
 $sv.StandardInput.Flush()
}
function Wait-Test([scriptblock]$condition,[string]$label,[int]$duration=20){
 $until=[DateTime]::UtcNow.AddSeconds($duration)
 while(!(& $condition)){
  if($sv.HasExited){throw "Server quit during $label"}
  if($client -and $client.Process.HasExited){throw "Client quit during $label"}
  if($peer -and $peer.Process.HasExited){throw "Peer quit during $label"}
  if([DateTime]::UtcNow -gt $until){throw "Time expired during $label"}
  Start-Sleep -Milliseconds 250
 }
}
function Read-Srv{
 if(Test-Path -LiteralPath $log){Get-Content -Raw -LiteralPath $log}
}
function Confirm-Transfer([string]$key,[int]$overflow,[int]$hand,[int]$solid){
 Wait-Test {Test-Path "$clientDir/$key.signal"} $key 90
 $valid="execute if data block 0 151 2 Items[{Slot:0b,id:`"minecraft:stone`",count:64}] if data block 0 151 2 Items[{Slot:1b,id:`"minecraft:stone`",count:$overflow}]"
 $valid+=" unless data block 0 151 2 Items[2] if data block 4 151 3 Items[{Slot:0b,id:`"minecraft:gravel`",count:64}] unless data block 4 151 3 Items[1]"
 $valid+=" unless data block -2 151 0 Items[0] if data block -1 151 -6 Items[{Slot:0b,id:`"minecraft:dirt`",count:8}]"
 $valid+=" if data entity $name Inventory[{Slot:10b,id:`"minecraft:stone`",count:5}] if data entity $name Inventory[{Slot:11b,id:`"minecraft:dirt`",count:6}]"
 if($key -eq 'second'){
    $valid+=" positioned 3.5 151 -1.5 if entity @a[name=$name,distance=..0.02]"
 }
 if($key -eq 'third'){
    $valid=$valid.Replace('Slot:10b','Slot:1b')
    $valid+=" unless data entity $name Inventory[{Slot:10b}]"
 }
 $valid+=" unless data entity $name Inventory[{Slot:9b}] unless data entity $name Inventory[{Slot:12b}] unless entity @e[type=minecraft:item]"
 $torchSlots=if($key -eq 'third'){@('13:64','20:16')}else{@('13:32','14:32')}
 foreach($pair in $torchSlots + @('16:3','17:4','18:64','19:6')){
    $slot,$count=$pair.Split(':')
    $kind=if($slot -in '13','14','20'){'torch'}else{'coal'}
    $valid+=" if data entity $name Inventory[{Slot:${slot}b,id:`"minecraft:$kind`",count:$count}]"
 }
 $valid+=" unless data entity $name Inventory[{Slot:2b}] unless data entity $name Inventory[{Slot:15b}]"
 if($key -eq 'third'){$valid+=" unless data entity $name Inventory[{Slot:14b}]"}
 if($hand -gt 0){$valid+=" if data entity $name Inventory[{Slot:0b,id:`"minecraft:stone`",count:$hand}]"}
 else{$valid+=" unless data entity $name Inventory[{Slot:0b}]"}
 foreach($command in @("data get entity $name Inventory","data get block 0 151 2 Items","data get block 4 151 3 Items","data get block -1 151 -6 Items","data get block -2 151 0 Items","$valid run say VERIFIED_$key")){
   Send-TestCommand $command
 }
 Wait-Test {(Read-Srv) -match "\[Server\] VERIFIED_$key"} "server count validation $key" 7
 Record-Check "PASS $key on server. Chest $solid stone, hand $hand, favorite 5, barrel 64 gravel, distant chest 8 dirt, player 6 dirt, empty chest unchanged and zero dropped items."
}
function Invoke-SharedCheck {
 $dirs=@($clientDir,$peerDir)
 foreach($cmd in @("gamemode survival $name","tp $name -0.5 151 0.5 0 0","tp $peerName 1.5 151 0.5 0 0",
    'data merge block 0 151 2 {Items:[]}','data merge block 4 151 3 {Items:[]}',
    'setblock 4 151 3 minecraft:air','setblock -2 151 0 minecraft:air','setblock 0 151 2 minecraft:air',
    'setblock 0 151 2 minecraft:chest[facing=north,type=left] strict',
    'setblock 1 151 2 minecraft:chest[facing=north,type=right] strict',
    'item replace block 0 151 2 container.26 with minecraft:stone 60',
    'item replace block 1 151 2 container.26 with minecraft:stone 60',
    'execute if block 0 151 2 minecraft:chest[type=left] if block 1 151 2 minecraft:chest[type=right] run say PAIRED')){
     Send-TestCommand $cmd
 }
 Wait-Test {(Read-Srv) -match '\[Server\] PAIRED'} 'double chest assembly' 6
 foreach($nick in $players){
    $n=if($nick -eq $name){13}else{17}
    Send-TestCommand "clear $nick"
    Send-TestCommand "item replace entity $nick inventory.0 with minecraft:stone $n"
    Send-TestCommand "item replace entity $nick inventory.1 with minecraft:stone 5"
    Send-TestCommand "item replace entity $nick weapon.offhand with minecraft:stone 4"
 }
 foreach($d in $dirs){'done' | Set-Content "$d/shared.ack"}
 Wait-Test {(Test-Path "$clientDir/armed.signal") -and (Test-Path "$peerDir/armed.signal")} 'shared preparation' 40
 $go=[DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()+1200
 foreach($d in $dirs){$go | Set-Content "$d/go.ack" -Encoding ascii}
 Wait-Test {(Test-Path "$clientDir/sharedDone.signal") -and (Test-Path "$peerDir/sharedDone.signal")} 'shared deposit' 20
 $a=[long[]]((Get-Content "$clientDir/timing.txt") -split ' ')
 $b=[long[]]((Get-Content "$peerDir/timing.txt") -split ' ')
 $overlap=[Math]::Min($a[2],$b[2])-[Math]::Max($a[0],$b[0])
 if($overlap -lt 1 -or $a[3] -ne 1 -or $b[3] -ne 1){throw "No concurrent double chest access, overlap $overlap ms"}
 Record-Check "PASS concurrent access $overlap ms, one open per player, inbound delay $($a[1]-$a[0]) and $($b[1]-$b[0]) ms"
 Start-Sleep -Milliseconds 850
 $valid='execute unless entity @e[type=minecraft:item]'
 foreach($nick in $players){
   Send-TestCommand "data get entity $nick Inventory"
   Send-TestCommand "data get entity $nick equipment"
   $valid+=" if data entity $nick Inventory[{Slot:10b,id:`"minecraft:stone`",count:5}] unless data entity $nick Inventory[1]"
   $valid+=" if data entity $nick equipment.offhand{id:`"minecraft:stone`",count:4}"
 }
 foreach($x in 0,1){
   Send-TestCommand "data get block $x 151 2 Items"
   $valid+=" if data block $x 151 2 Items[{Slot:26b,id:`"minecraft:stone`",count:64}]"
 }
 foreach($x in 0,1){
   $other=1-$x
   Send-TestCommand "$valid if data block $x 151 2 Items[{Slot:0b,id:`"minecraft:stone`",count:22}] unless data block $x 151 2 Items[2] unless data block $other 151 2 Items[1] run say VERIFIED_shared"
 }
 Wait-Test {(Read-Srv) -match '\[Server\] VERIFIED_shared'} 'shared server count validation' 7
 Record-Check "PASS shared chest 120 + 13 + 17 = 150 stone across both halves. Each kept 5 marked and 4 offhand. No drops."
 foreach($d in $dirs){'done' | Set-Content "$d/verified.ack"}
}
try{
 $sv=[Diagnostics.Process]::Start($start)
 $stdout=$sv.StandardOutput.ReadToEndAsync()
 $stderr=$sv.StandardError.ReadToEndAsync()
 Record-Check "$Loader run $run, server PID $($sv.Id) port $port"
 Wait-Test {(Read-Srv) -match 'Starting Minecraft server on '} 'server bind' 65
 $line=Get-Content -LiteralPath $log | Where-Object {$_ -match 'Starting Minecraft server on '} | Select-Object -First 1
 if(!$line.EndsWith("127.0.0.1:$port")){throw 'Unexpected binding'}
 Record-Check "PASS $line"
 Wait-Test {(Read-Srv) -match 'Done \('} 'world generation' 90

 $listen=netstat.exe -ano -p TCP | Where-Object {$_ -match ("\sLISTENING\s+" + $sv.Id + "\s*$")}
 if(@($listen).Count -ne 1 -or $listen -notmatch "127\.0\.0\.1:$port\s"){throw "Unexpected server listeners $listen"}
 Record-Check "PASS single loopback listener on 127.0.0.1:$port"
 Send-TestCommand "gamerule minecraft:command_blocks_work false"
 Wait-Test {(Read-Srv) -match "command_blocks_work.*false"} "disable command blocks"
 $props=Get-Content "$server/server.properties"
 foreach($s in @('server-ip=127.0.0.1','white-list=true','enforce-whitelist=true',"max-players=$($players.Count)",'enable-query=false','enable-rcon=false','enable-jmx-monitoring=false','enable-status=false','management-server-enabled=false')){
    if($props -notcontains $s){throw "Configuration mismatch $s"}
 }
 $actual=@((Get-Content "$server/whitelist.json" -Raw | ConvertFrom-Json))
 if((Get-Content "$server/ops.json" -Raw|ConvertFrom-Json) -or $actual.Count -ne $players.Count){throw 'Unexpected operators or allowlist'}
 foreach($entry in $allowed){
   if(!($actual | Where-Object {$_.name -eq $entry.name -and $_.uuid -eq $entry.uuid})){throw "Missing test allowlist entry"}
 }
 Record-Check "PASS $($players.Count) profile allowlist, no operators, remote console, status, JMX, query and command blocks off."
 $client=& "$PSScriptRoot/guest-client.ps1" -Game $Game -Install $Install -Loader $Loader -Dir $clientDir -Player $name -Port $port -DelayMs $DelayMs -Shared:$Shared
 Wait-Test {Test-Path "$clientDir/ready.signal"} 'login' 225
 if($Shared){
   $peer=& "$PSScriptRoot/guest-client.ps1" -Game $Game -Install $Install -Loader $Loader -Dir $peerDir -Player $peerName -Port $port -DelayMs $DelayMs -Shared -Peer
   Wait-Test {Test-Path "$peerDir/ready.signal"} 'peer login' 225
 }
 Send-TestCommand "forceload add -16 -16 16 16"
 Start-Sleep -Milliseconds 850
 foreach($slot in 12..26){Send-TestCommand "item replace entity $name inventory.$slot with minecraft:paper 1"}
 foreach($slot in 1,3,4,5,6,7,8){Send-TestCommand "item replace entity $name hotbar.$slot with minecraft:paper 1"}
 foreach($cmd in @('fill -4 150 -4 4 150 4 minecraft:stone',"tp $name 0.5 151 0.35 0 0",
    'setblock 0 151 2 minecraft:chest','setblock 4 151 3 minecraft:barrel','setblock -2 151 0 minecraft:chest','setblock -1 151 -6 minecraft:chest',
    'item replace block 0 151 2 container.0 with minecraft:stone 60','item replace block 4 151 3 container.0 with minecraft:gravel 60','item replace block -1 151 -6 container.0 with minecraft:dirt 8',
    "item replace entity $name inventory.4 with minecraft:torch 32","item replace entity $name inventory.5 with minecraft:torch 7",
    "item replace entity $name inventory.6 with minecraft:torch 9","item replace entity $name hotbar.2 with minecraft:torch 16",
    "item replace entity $name inventory.7 with minecraft:coal 3","item replace entity $name inventory.8 with minecraft:coal 4",
    "item replace entity $name inventory.9 with minecraft:coal 50","item replace entity $name inventory.10 with minecraft:coal 20",
    "item replace entity $name inventory.11 with minecraft:paper 16",
    "item replace entity $name hotbar.0 with minecraft:stone 7","item replace entity $name inventory.0 with minecraft:stone 13","item replace entity $name inventory.1 with minecraft:stone 5","item replace entity $name inventory.2 with minecraft:dirt 6","item replace entity $name inventory.3 with minecraft:gravel 4")){
     Send-TestCommand $cmd
 }
 Confirm-Transfer 'first' 9 7 73
 # Actual chest at (0,151,2). Eye to its nearest corner is 4.45 blocks,
 # but the center-directed hit is 4.56 blocks away in Survival (reach 4.5).
 Send-TestCommand "tp $name 3.5 151 -1.5 0 0"
 Send-TestCommand "execute positioned 3.5 151 -1.5 if entity @a[name=$name,distance=..0.02] run say AT_EDGE"
 Wait-Test {(Read-Srv) -match '\[Server\] AT_EDGE'} 'move to chest edge' 7
 'done' | Set-Content "$clientDir/first.ack"
 Confirm-Transfer 'second' 16 0 80
 Record-Check 'PASS seven stone sent into a chest from the edge of Survival reach'
 Send-TestCommand "item replace entity $name inventory.11 with minecraft:torch 16"
 Send-TestCommand "item replace entity $name hotbar.1 with minecraft:air"
 Send-TestCommand "gamemode creative $name"
 Send-TestCommand "item replace entity $name hotbar.0 with minecraft:stone 4"
 Send-TestCommand "item replace entity $name inventory.0 with minecraft:stone 3"
 Confirm-Transfer 'third' 19 4 83
 if($Shared){
    Invoke-SharedCheck
    if(!$peer.Process.WaitForExit(20000)){throw "Peer did not exit"}
    if($peer.Process.ExitCode -ne 0 -or $peer.Stdout.Result -notmatch '\[PocketGuest\] PASS ALL'){throw 'Missing peer final result'}
 }else{
    'done' | Set-Content "$clientDir/third.ack"
 }
 if(!$client.Process.WaitForExit(18000)){throw 'Client did not exit'}
 if($client.Process.ExitCode -ne 0 -or $client.Stdout.Result -notmatch '\[PocketGuest\] PASS ALL'){throw 'Missing client final result'}
 Record-Check "PASS ALL"
}finally{
 if($sv){
  if(!$sv.HasExited){
   try{Send-TestCommand 'stop'}catch{}
   if(!$sv.WaitForExit(18000)){$sv.Kill()
     $sv.WaitForExit()}
  }
  $stdout.Result | Set-Content "$server/console.txt"
  $stderr.Result | Set-Content "$server/error.txt"
  $check=[Net.Sockets.TcpClient]::new()
  try {
   try{$check.Connect('127.0.0.1',$port)}catch{}
   if($check.Connected){throw 'Port unexpectedly accepts connections'}
   Record-Check "PASS server stopped, port $port closed"
  }finally{$check.Dispose()}
 }
 if($peer){
  if(!$peer.Process.WaitForExit(8000)){$peer.Process.Kill();$peer.Process.WaitForExit()}
  $peer.Stdout.Result | Set-Content "$peerDir/client.log"
  $peer.Stderr.Result | Set-Content "$peerDir/error.log"
 }
 if($client){
  if(!$client.Process.WaitForExit(8000)){$client.Process.Kill()
   $client.Process.WaitForExit()}
  $client.Stdout.Result | Set-Content "$clientDir/client.log"
  $client.Stderr.Result | Set-Content "$clientDir/error.log"
 }
}
