<#
.SYNOPSIS
  Run available automated NightWatch validation checks and test suites.
#>
[CmdletBinding()]
param()

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$root = Get-NightWatchRoot
$docker = Resolve-DockerCommand

Write-Host "==> Validating docker-compose.yml across all profiles..."
& $docker compose -f (Join-Path $root "docker-compose.yml") --profile core --profile monitoring --profile demo --profile observability --profile ai --profile cassandra-cluster config -q
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "==> Validating JSON schemas & examples..."
python -c "import json, pathlib; [json.loads(p.read_text(encoding='utf-8')) for p in pathlib.Path(r'$root').rglob('*.json')]"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if (Test-Path (Join-Path $root "backend\mvnw.cmd")) {
    Write-Host "==> Running backend tests..."
    Push-Location (Join-Path $root "backend")
    .\mvnw.cmd test
    $code = $LASTEXITCODE
    Pop-Location
    if ($code -ne 0) { exit $code }
}

if (Test-Path (Join-Path $root "ai-service\pyproject.toml")) {
    Write-Host "==> Running ai-service checks..."
    Push-Location (Join-Path $root "ai-service")
    pytest -m "not ollama_integration"
    $code = $LASTEXITCODE
    Pop-Location
    if ($code -ne 0) { exit $code }
}

if (Test-Path (Join-Path $root "frontend\package.json")) {
    Write-Host "==> Running frontend checks..."
    Push-Location (Join-Path $root "frontend")
    npm test -- --run
    $code = $LASTEXITCODE
    Pop-Location
    if ($code -ne 0) { exit $code }
}

Write-Host "All available checks passed."
