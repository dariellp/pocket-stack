$params=& "$w/loaders/parameters.ps1" -Loader $Loader -GameDir $dir -Install $Install -Game $Game
$cp=$params.RuntimeClasspath
$profileName=$params.ProfileName
$main=$params.Main
$extra=$params.Extra
$jvm=@('-Xmx3G','-Dpocketstack.disposable=true',"-Dpocketstack.mode=$Mode")+$params.Jvm
Copy-Item "$w/test-$Loader-$Game.jar" "$dir/mods"

