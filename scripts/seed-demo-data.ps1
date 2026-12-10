<#
.SYNOPSIS
  Apply non-production demo seed records to Cassandra.
#>
[CmdletBinding()]
param()

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$docker = Resolve-DockerCommand
& $docker exec nightwatch-cassandra cqlsh -f "/opt/nightwatch/database/seeds/dev_seed.cql"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host "Demo seed data applied."
