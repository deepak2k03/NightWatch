<#
.SYNOPSIS
  DESTRUCTIVE: Stop NightWatch containers and DELETE all persistent Docker volumes.
  Requires explicit -ConfirmDestructive switch.
#>
[CmdletBinding()]
param(
    [switch]$ConfirmDestructive
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

if (-not $ConfirmDestructive) {
    Write-Error "Refusing destructive reset without -ConfirmDestructive. Volumes were NOT deleted."
    exit 1
}

$root = Get-NightWatchRoot
$docker = Resolve-DockerCommand
& $docker compose -f (Join-Path $root "docker-compose.yml") --profile core --profile monitoring --profile demo --profile observability --profile ai --profile cassandra-cluster down -v --remove-orphans
exit $LASTEXITCODE
