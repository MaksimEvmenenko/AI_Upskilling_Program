param(
    [string]$Endpoint = "http://localhost:8000"
)

$ErrorActionPreference = "Stop"

Write-Host "Populating DynamoDB tables with sample data at endpoint: $Endpoint" -ForegroundColor Cyan

Write-Host "`n========================================"
Write-Host "Populating log records table" -ForegroundColor Yellow
Write-Host "========================================"

$scriptPath = Join-Path $PSScriptRoot "logs\populate-log-records-data.ps1"
& $scriptPath -Endpoint $Endpoint

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Failed to populate log records table" -ForegroundColor Red
    exit 1
}

# Add more data population scripts here as needed
# & (Join-Path $PSScriptRoot "other-folder\populate-another-table-data.ps1") -Endpoint $Endpoint

Write-Host "`n========================================"
Write-Host "All DynamoDB data population completed successfully!" -ForegroundColor Green
Write-Host "========================================"
