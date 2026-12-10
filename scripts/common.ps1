# Shared PowerShell helpers for NightWatch operational scripts.

function Get-NightWatchRoot {
    return (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
}

function Resolve-DockerCommand {
    $cmd = Get-Command "docker" -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $userBin = Join-Path $env:LOCALAPPDATA "Programs\DockerDesktop\resources\bin"
    $userDocker = Join-Path $userBin "docker.exe"
    if (Test-Path $userDocker) {
        $env:PATH = "$userBin;$env:PATH"
        return $userDocker
    }

    $sysBin = "C:\Program Files\Docker\Docker\resources\bin"
    $sysDocker = Join-Path $sysBin "docker.exe"
    if (Test-Path $sysDocker) {
        $env:PATH = "$sysBin;$env:PATH"
        return $sysDocker
    }

    throw "Docker CLI not found in PATH or standard Docker Desktop directories."
}

function Read-DotEnv {
    param([string]$EnvPath)
    $map = @{}
    if (-not (Test-Path $EnvPath)) { return $map }
    foreach ($line in Get-Content $EnvPath) {
        $trimmed = $line.Trim()
        if ([string]::IsNullOrWhiteSpace($trimmed) -or $trimmed.StartsWith("#")) { continue }
        $idx = $trimmed.IndexOf("=")
        if ($idx -lt 1) { continue }
        $key = $trimmed.Substring(0, $idx).Trim()
        $val = $trimmed.Substring($idx + 1).Trim()
        $map[$key] = $val
    }
    return $map
}
