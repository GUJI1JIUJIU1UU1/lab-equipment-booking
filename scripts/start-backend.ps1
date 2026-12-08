$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$envPath = Join-Path $projectRoot '.env'
if (-not (Test-Path -LiteralPath $envPath)) { throw 'Copy .env.example to .env and fill in local configuration first.' }
$allowed = @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'JWT_SECRET', 'ADMIN_USERNAME', 'ADMIN_PASSWORD', 'ADMIN_NICK_NAME', 'CORS_ORIGINS', 'TOKEN_TTL', 'SERVER_PORT')
foreach ($line in (Get-Content -LiteralPath $envPath -Encoding UTF8)) {
    $trimmed = $line.Trim()
    if ($trimmed.Length -eq 0 -or $trimmed.StartsWith('#')) { continue }
    $pair = $trimmed.Split('=', 2)
    if ($pair.Length -eq 2 -and $allowed -contains $pair[0].Trim()) {
        [Environment]::SetEnvironmentVariable($pair[0].Trim(), $pair[1], 'Process')
    }
}
if ([string]::IsNullOrWhiteSpace($env:JWT_SECRET)) { throw 'JWT_SECRET is required.' }
Push-Location (Join-Path $projectRoot 'backend')
try {
    & mvn spring-boot:run
    if ($LASTEXITCODE -ne 0) { throw 'Backend startup failed. See Maven output.' }
} finally { Pop-Location }
