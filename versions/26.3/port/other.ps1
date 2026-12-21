$params=& "$w/loaders/parameters.ps1" -Loader $Loader -GameDir $dir
$cp=$params.RuntimeClasspath
$profileName=$params.ProfileName
$main=$params.Main
$extra=$params.Extra
$jvm=@('-Xmx3G','-Dpocketstack.disposable=true',"-Dpocketstack.mode=$Mode")+$params.Jvm
Copy-Item "$w/test-$Loader.jar" "$dir/mods"

