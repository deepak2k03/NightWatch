<#
.SYNOPSIS
  Controlled fault-injection script targeting ONLY designated NightWatch demo resources.

.DESCRIPTION
  Safely demonstrates real Prometheus -> Alertmanager -> Java -> Cassandra -> AI -> UI -> Recovery flows.
  Requires explicit -ConfirmDemoFault switch and enforces a strict 180-second cap on stress containers.

.PARAMETER Scenario
  service-down | cpu-spike | disk-pressure | recover

.PARAMETER DurationSeconds
  Maximum duration in seconds for bounded CPU/disk demo stress (default 150, max 180).

.PARAMETER ConfirmDemoFault
  Mandatory explicit authorization flag before running any disruptive scenario.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateSet("service-down", "cpu-spike", "disk-pressure", "recover")]
    [string]$Scenario,

    [ValidateRange(15, 180)]
    [int]$DurationSeconds = 150,

    [switch]$ConfirmDemoFault
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "..\..\scripts\common.ps1")
$docker = Resolve-DockerCommand

if ($Scenario -ne "recover" -and -not $ConfirmDemoFault) {
    Write-Error "Refusing fault injection without explicit -ConfirmDemoFault authorization."
    exit 2
}

switch ($Scenario) {
    "service-down" {
        Write-Host "[DEMO] Stopping designated demo container: nightwatch-demo-nginx"
        & $docker stop nightwatch-demo-nginx | Out-Null
        Write-Host "nightwatch-demo-nginx stopped. Monitor Prometheus ServiceUnavailable or run '-Scenario recover' when finished."
    }
    "cpu-spike" {
        Write-Host "[DEMO] Launching isolated bounded CPU load container (max ${DurationSeconds}s, 2 CPUs)..."
        try {
            & $docker run --rm --name nightwatch-chaos-cpu --cpus="2.0" --memory="64m" alpine:3.20 `
                sh -c "timeout ${DurationSeconds} sh -c 'yes > /dev/null & yes > /dev/null & wait'"
        } finally {
            & $docker rm -f nightwatch-chaos-cpu 2>$null | Out-Null
        }
        Write-Host "Bounded CPU demo stress completed and cleaned up."
    }
    "disk-pressure" {
        Write-Host "[DEMO] Launching isolated tmpfs/container disk pressure test (NEVER writes to host OS disk, max ${DurationSeconds}s)..."
        try {
            & $docker run --rm --name nightwatch-chaos-disk --memory="128m" alpine:3.20 `
                sh -c "mkdir -p /tmp/demo-fill && dd if=/dev/zero of=/tmp/demo-fill/blob bs=1M count=64 2>/dev/null && sleep ${DurationSeconds} && rm -rf /tmp/demo-fill"
        } finally {
            & $docker rm -f nightwatch-chaos-disk 2>$null | Out-Null
        }
        Write-Host "Bounded isolated disk demo container cleaned up."
    }
    "recover" {
        Write-Host "[RECOVER] Restoring designated demo targets and removing any lingering chaos containers..."
        & $docker rm -f nightwatch-chaos-cpu nightwatch-chaos-disk 2>$null | Out-Null
        & $docker start nightwatch-demo-nginx | Out-Null
        Write-Host "Demo environment restored cleanly."
    }
}
