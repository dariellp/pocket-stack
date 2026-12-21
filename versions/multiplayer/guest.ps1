param([Parameter(Mandatory)][ValidateSet('1.20.1','1.21.11')][string]$Game,[Parameter(Mandatory)][string]$LegacyRoot,[ValidateSet('fabric','neoforge','forge')][string]$Loader='fabric', [switch]$AcceptEula, [string]$Jar="$PSScriptRoot/../../work/$Game-server.jar")
$ErrorActionPreference='Stop'
if(!$AcceptEula){throw "Read and accept the Minecraft EULA before running this test."}
$jar=(Resolve-Path -LiteralPath $Jar).Path
$expected=if($Game -eq '1.20.1'){'84194a2f286ef7c14ed7ce0090dba59902951553'}else{'64bb6d763bed0a9f1d632ec347938594144943ed'}
if((Get-FileHash $jar -Algorithm SHA1).Hash -ne $expected){throw 'Unexpected server jar'}
$token=[guid]::NewGuid().ToString('N')
$name="PS"+$token.Substring(0,12)
$run="$PSScriptRoot/runs/guest-$Game-$Loader-"+$token.Substring(12,7)
$server=(New-Item -ItemType Directory -Path "$run/server").FullName
$clientDir=(New-Item -ItemType Directory -Path "$run/client").FullName
$log="$server/logs/latest.log"
$loop=[Net.IPAddress]::Loopback
$probe=[Net.Sockets.TcpListener]::new($loop,0)
try{
 $probe.Start()
 $port=$probe.LocalEndpoint.Port
}finally{$probe.Stop()}
# Java's nameUUIDFromBytes convention for local offline Minecraft profiles.
$bytes=[Security.Cryptography.MD5]::HashData([Text.Encoding]::UTF8.GetBytes("OfflinePlayer:$name"))
$bytes[6]=($bytes[6] -band 15) -bor 48
$bytes[8]=($bytes[8] -band 63) -bor 128
$id=[Guid]::Parse([Convert]::ToHexString($bytes)).ToString()
ConvertTo-Json -InputObject @(@{name=$name;uuid=$id}) | Set-Content "$server/whitelist.json" -Encoding ascii
'[]' | Set-Content "$server/ops.json" -Encoding ascii
'eula=true' | Set-Content "$server/eula.txt" -Encoding ascii
@("server-ip=127.0.0.1","server-port=$port","max-players=1","white-list=true","enforce-whitelist=true",
  "management-server-enabled=false","management-server-host=127.0.0.1","enable-query=false","enable-rcon=false","enable-jmx-monitoring=false","enable-status=false","enable-command-block=false",
  "online-mode=false","enforce-secure-profile=false","prevent-proxy-connections=true","log-ips=false","use-native-transport=false",
  "level-type=minecraft:flat","generate-structures=false","level-seed=3366","difficulty=peaceful","gamemode=survival",
  "spawn-protection=0","spawn-animals=false","spawn-monsters=false","spawn-npcs=false","view-distance=4","simulation-distance=5",
  "network-compression-threshold=256","player-idle-timeout=2","pvp=false","allow-nether=false") | Set-Content "$server/server.properties" -Encoding ascii
$start=[Diagnostics.ProcessStartInfo]::new("C:/Program Files/Java/jdk-21/bin/java.exe")
$start.WorkingDirectory=$server
$start.UseShellExecute=$false
$start.CreateNoWindow=$true
$start.RedirectStandardInput=$true
$start.RedirectStandardOutput=$true
$start.RedirectStandardError=$true
foreach($arg in @('-Xmx1400m','-XX:ActiveProcessorCount=4','-Djava.net.preferIPv4Stack=true','-jar',$jar,'nogui')){$start.ArgumentList.Add($arg)}
$client=$null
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
 $valid+=" unless data block 0 151 2 Items[2] if data block 2 151 0 Items[{Slot:0b,id:`"minecraft:gravel`",count:64}] unless data block 2 151 0 Items[1]"
 $valid+=" unless data block -2 151 0 Items[0] if data block 0 151 -12 Items[{Slot:0b,id:`"minecraft:dirt`",count:8}]"
 $valid+=" if data entity $name Inventory[{Slot:10b,id:`"minecraft:stone`",count:5}] if data entity $name Inventory[{Slot:11b,id:`"minecraft:dirt`",count:6}]"
 if($key -eq 'third'){
    $valid=$valid.Replace('Slot:10b','Slot:1b')
    $valid+=" unless data entity $name Inventory[{Slot:10b}]"
 }
 $valid+=" unless data entity $name Inventory[{Slot:9b}] unless data entity $name Inventory[{Slot:12b}] unless entity @e[type=minecraft:item]"
 if($hand -gt 0){$valid+=" if data entity $name Inventory[{Slot:0b,id:`"minecraft:stone`",count:$hand}]"}
 else{$valid+=" unless data entity $name Inventory[{Slot:0b}]"}
 if($Game -eq '1.20.1'){$valid=$valid -replace 'count:(\d+)','Count:$1b'}
 foreach($command in @("data get entity $name Inventory","data get block 0 151 2 Items","data get block 2 151 0 Items","data get block 0 151 -12 Items","data get block -2 151 0 Items","$valid run say VERIFIED_$key")){
   Send-TestCommand $command
 }
 Wait-Test {(Read-Srv) -match "\[Server\] VERIFIED_$key"} "server count validation $key" 7
 Record-Check "PASS $key on server. Chest $solid stone, hand $hand, favorite 5, barrel 64 gravel, distant chest 8 dirt, player 6 dirt, empty chest unchanged and zero dropped items."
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
 if($Game -eq '1.21.11'){
 Send-TestCommand "gamerule minecraft:command_blocks_work false"
 Wait-Test {(Read-Srv) -match "command_blocks_work.*false"} "disable command blocks"
 }
 $props=Get-Content "$server/server.properties"
 foreach($s in @('server-ip=127.0.0.1','white-list=true','enforce-whitelist=true','max-players=1','enable-query=false','enable-rcon=false','enable-jmx-monitoring=false','enable-status=false','management-server-enabled=false')){
    if($Game -eq '1.20.1' -and $s -eq 'management-server-enabled=false'){continue}
    if($props -notcontains $s){throw "Configuration mismatch $s"}
 }
 if($Game -eq '1.20.1' -and $props -notcontains 'enable-command-block=false'){throw 'Command blocks enabled'}
 if((Get-Content "$server/ops.json" -Raw|ConvertFrom-Json) -or @((Get-Content "$server/whitelist.json" -Raw|ConvertFrom-Json)).Count -ne 1){throw 'Unexpected operators or allowlist'}
 Record-Check "PASS single profile allowlist, no operators, remote console, status, JMX, query and command blocks off."
 $client=& "$PSScriptRoot/guest-client.ps1" -Game $Game -LegacyRoot $LegacyRoot -Loader $Loader -Dir $clientDir -Player $name -Port $port
 Wait-Test {Test-Path "$clientDir/ready.signal"} 'login' 225
 Send-TestCommand "forceload add -16 -16 16 16"
 Start-Sleep -Milliseconds 850
 foreach($cmd in @('fill -4 150 -4 4 150 4 minecraft:stone',"tp $name 0.5 151 0.5 0 0",
    'setblock 0 151 2 minecraft:chest','setblock 2 151 0 minecraft:barrel','setblock -2 151 0 minecraft:chest','setblock 0 151 -12 minecraft:chest',
    'item replace block 0 151 2 container.0 with minecraft:stone 60','item replace block 2 151 0 container.0 with minecraft:gravel 60','item replace block 0 151 -12 container.0 with minecraft:dirt 8',
    "item replace entity $name hotbar.0 with minecraft:stone 7","item replace entity $name inventory.0 with minecraft:stone 13","item replace entity $name inventory.1 with minecraft:stone 5","item replace entity $name inventory.2 with minecraft:dirt 6","item replace entity $name inventory.3 with minecraft:gravel 4")){
     Send-TestCommand $cmd
 }
 Confirm-Transfer 'first' 9 7 73
 'done' | Set-Content "$clientDir/first.ack"
 Confirm-Transfer 'second' 16 0 80
 Send-TestCommand "gamemode creative $name"
 Send-TestCommand "item replace entity $name hotbar.0 with minecraft:stone 4"
 Send-TestCommand "item replace entity $name inventory.0 with minecraft:stone 3"
 Confirm-Transfer 'third' 19 4 83
 'done' | Set-Content "$clientDir/third.ack"
 if(!$client.Process.WaitForExit(18000)){throw 'Client did not exit'}
 if($client.Process.ExitCode -ne 0 -or $client.Stdout.Result -notmatch '\[PocketGuest\] PASS ALL'){throw 'Missing client final result'}
 if(@($client.Stdout.Result -split "\n" | Where-Object {$_ -match '\[PocketGuest\] PASS '}).Count -ne 18){throw 'Unexpected check count'}
 if(@(Get-Content $log|Where-Object {$_ -match 'joined the game'}).Count -ne 1){throw 'Unexpected join count'}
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
 if($client){
  if(!$client.Process.WaitForExit(8000)){$client.Process.Kill()
   $client.Process.WaitForExit()}
  $client.Stdout.Result | Set-Content "$clientDir/client.log"
  $client.Stderr.Result | Set-Content "$clientDir/error.log"
 }
}
