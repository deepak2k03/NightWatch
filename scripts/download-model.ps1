<#
.SYNOPSIS
  Pull the configured Ollama model (host-installed Ollama or nightwatch-ollama container).
#>
[CmdletBinding()]
param(
    [switch]$Container,
    [string]$Model
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$root = Get-NightWatchRoot
$envVars = Read-DotEnv -EnvPath (Join-Path $root ".env")
if ([string]::IsNullOrWhiteSpace($Model)) {
    $Model = $envVars["OLLAMA_MODEL"]
    if ([string]::IsNullOrWhiteSpace($Model)) { $Model = "qwen2.5:3b" }
}

if ($Container) {
    $docker = Resolve-DockerCommand
    Write-Host "Pulling Ollama model '$Model' inside nightwatch-ollama container..."
    & $docker exec nightwatch-ollama ollama pull $Model
    exit $LASTEXITCODE
}

$ollamaCmd = Get-Command "ollama" -ErrorAction SilentlyContinue
if (-not $ollamaCmd) {
    throw "Host 'ollama' CLI not found. Install Ollama or pass -Container with the 'ai' profile running."
}
Write-Host "Pulling Ollama model '$Model' on host..."
& $ollamaCmd.Source pull $Model
exit $LASTEXITCODE
