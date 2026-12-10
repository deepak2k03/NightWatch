<#
.SYNOPSIS
  Wait for Cassandra health and apply all idempotent CQL migrations in database/migrations/.
#>
[CmdletBinding()]
param(
    [int]$TimeoutSeconds = 120
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$root = Get-NightWatchRoot
$docker = Resolve-DockerCommand

$deadline = (Get-Date).AddSeconds($TimeoutSeconds)
$ready = $false
$prevErrPref = $ErrorActionPreference
$ErrorActionPreference = "Continue"
while ((Get-Date) -lt $deadline) {
    & $docker exec nightwatch-cassandra cqlsh -e "SELECT release_version FROM system.local;" 2>&1 | Out-Null
    if ($LASTEXITCODE -eq 0) {
        $ready = $true
        break
    }
    Start-Sleep -Seconds 3
}
$ErrorActionPreference = $prevErrPref

if (-not $ready) {
    throw "Timed out waiting for nightwatch-cassandra to become ready."
}

$migrations = Get-ChildItem (Join-Path $root "database\migrations\V*.cql") | Sort-Object Name
foreach ($mig in $migrations) {
    Write-Host "Applying migration: $($mig.Name)"
    & $docker exec nightwatch-cassandra cqlsh -f "/opt/nightwatch/database/migrations/$($mig.Name)"
    if ($LASTEXITCODE -ne 0) {
        throw "Failed applying migration $($mig.Name)"
    }
}
Write-Host "All CQL migrations applied."
