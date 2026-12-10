<#
.SYNOPSIS
  Stop NightWatch containers gracefully WITHOUT deleting persistent volumes.
#>
[CmdletBinding()]
param(
    [string[]]$Profiles = @("core", "monitoring", "demo", "observability", "ai", "cassandra-cluster")
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$root = Get-NightWatchRoot
$docker = Resolve-DockerCommand
$args = @("compose", "-f", (Join-Path $root "docker-compose.yml"))
foreach ($p in $Profiles) {
    $args += @("--profile", $p)
}
$args += @("down")

& $docker @args
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host "Stopped NightWatch containers (volumes preserved)."
