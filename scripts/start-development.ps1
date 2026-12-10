<#
.SYNOPSIS
  Start NightWatch Docker Compose profiles.
#>
[CmdletBinding()]
param(
    [string[]]$Profiles = @("core", "monitoring", "demo", "observability")
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$root = Get-NightWatchRoot
$tokenPath = Join-Path $root "infrastructure\alertmanager\webhook-token"
if (-not (Test-Path $tokenPath)) {
    & (Join-Path $PSScriptRoot "setup-local.ps1")
}

$docker = Resolve-DockerCommand
$args = @("compose", "-f", (Join-Path $root "docker-compose.yml"))
foreach ($p in $Profiles) {
    $args += @("--profile", $p)
}
$args += @("up", "-d")

Write-Host "Starting profiles: $($Profiles -join ', ')"
& $docker @args
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
