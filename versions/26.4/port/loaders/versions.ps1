# Pin client patch inputs independently for the two Minecraft protocols.
if ($Game -eq '26.4.1') {
    $neoVersion='26.4.1.7-beta'
    $forgeVersion='26.4.1-68.0.4'
    $neoHash='48b18a9dc94dc87e201bd9b8f3db4207efe09640c05c321e8ce7d0b87014c2df'
    $forgeHash='3541983ff61d10be5cb4c87fcb68693f90ba50f2'
    $clientHash='c51ee711a01fe08367403248f57ab6be85b372ac'
    $serverHash='20079a472e74225dc17f924ae69eb7710b372f58'
} else {
    $neoVersion='26.4.0.34-beta'
    $forgeVersion='26.4-67.0.8'
    $neoHash='a58bccb39196b36da5faa61a60c4c4a2e5ade52474f902ad0d6559bbf9d30a10'
    $forgeHash='a294978a627da62d5bc939ec24c8943c71003ca2'
    $clientHash='4c2bf9e253762186ec9d85a4583ace96caa2a82e'
    $serverHash='61082a6d523bb729ae1e775a0c3c74bdee576c27'
}
