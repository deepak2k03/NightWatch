<#
.SYNOPSIS
  Initialize local NightWatch .env, Alertmanager webhook token, and verify prerequisites.
#>
[CmdletBinding()]
param()

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$root = Get-NightWatchRoot
$envExample = Join-Path $root ".env.example"
$envFile = Join-Path $root ".env"

if (-not (Test-Path $envFile)) {
    Copy-Item $envExample $envFile
    Write-Host "Created .env from .env.example. Update change-me-* values before non-local use."
} else {
    Write-Host ".env already exists; preserving existing configuration."
}

$envVars = Read-DotEnv -EnvPath $envFile
$webhookSecret = $envVars["NIGHTWATCH_WEBHOOK_SECRET"]
if ([string]::IsNullOrWhiteSpace($webhookSecret)) {
    $webhookSecret = "change-me-alertmanager-webhook-token"
}

$tokenDir = Join-Path $root "infrastructure\alertmanager"
New-Item -ItemType Directory -Force -Path $tokenDir | Out-Null
$tokenPath = Join-Path $tokenDir "webhook-token"
[System.IO.File]::WriteAllText($tokenPath, $webhookSecret, [System.Text.UTF8Encoding]::new($false))
Write-Host "Wrote Alertmanager webhook token file at $tokenPath"

$docker = Resolve-DockerCommand
& $docker --version
& $docker compose version
Write-Host "Setup complete."
