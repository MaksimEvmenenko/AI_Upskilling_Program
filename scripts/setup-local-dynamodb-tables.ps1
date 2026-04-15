param(
    [string]$Endpoint = "http://localhost:8000"
)

$ErrorActionPreference = "Stop"

Write-Host "Setting up DynamoDB tables at endpoint: $Endpoint" -ForegroundColor Cyan

Write-Host "`n========================================"
Write-Host "Setting up log records table" -ForegroundColor Yellow
Write-Host "========================================"

$scriptPath = Join-Path $PSScriptRoot "logs\setup-log-records-table.ps1"
& $scriptPath -Endpoint $Endpoint

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Failed to setup log records table" -ForegroundColor Red
    exit 1
}

# Add more table setup scripts here as needed
# & (Join-Path $PSScriptRoot "other-folder\setup-another-table.ps1") -Endpoint $Endpoint

Write-Host "`n========================================"
Write-Host "All DynamoDB table setup completed successfully!" -ForegroundColor Green
Write-Host "========================================"
