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
python -c "import json, pathlib; [json.loads(p.read_text(encoding='utf-8')) for p in pathlib.Path(r'$root').rglob('*.json') if not any(part in {'node_modules', 'target', 'dist', '.venv', '.git'} for part in p.parts)]"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if (Test-Path (Join-Path $root "backend\pom.xml")) {
    Write-Host "==> Running backend tests..."
    if (Test-Path (Join-Path $root "backend\mvnw.cmd")) {
        Push-Location (Join-Path $root "backend")
        .\mvnw.cmd test
        $code = $LASTEXITCODE
        Pop-Location
        if ($code -ne 0) { exit $code }
    } else {
        $backendDir = Join-Path $root "backend"
        & $docker run --rm --add-host=host.docker.internal:host-gateway `
            -v "${backendDir}:/workspace" -v nightwatch-m2:/root/.m2 `
            -v /var/run/docker.sock:/var/run/docker.sock `
            -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal `
            -w /workspace maven:3.9.9-eclipse-temurin-21-alpine `
            mvn -B test -DforkCount=0
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
}

if (Test-Path (Join-Path $root "ai-service\pyproject.toml")) {
    Write-Host "==> Running ai-service Ruff & Pytest checks..."
    $aiMount = Join-Path $root "ai-service"
    $pbMount = Join-Path $root "playbooks"
    $ctMount = Join-Path $root "contracts"
    & $docker run --rm `
        -v "${aiMount}:/workspace/ai-service" `
        -v "${pbMount}:/workspace/playbooks:ro" `
        -v "${ctMount}:/workspace/contracts:ro" `
        -w /workspace/ai-service `
        nightwatch-ai-service:latest `
        sh -c "ruff check app tests && pytest -m 'not ollama_integration'"
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

if (Test-Path (Join-Path $root "frontend\package.json")) {
    Write-Host "==> Running frontend lint, typecheck, unit tests, and build..."
    Push-Location (Join-Path $root "frontend")
    npm run lint
    if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }
    npm test
    if ($LASTEXITCODE -ne 0) { Pop-Location; exit $LASTEXITCODE }
    npm run build
    $code = $LASTEXITCODE
    Pop-Location
    if ($code -ne 0) { exit $code }
}

Write-Host "All available checks passed."
