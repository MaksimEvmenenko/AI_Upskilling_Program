param(
    [string]$Endpoint = "http://localhost:8000"
)

$ErrorActionPreference = "Stop"

$tableName = "log_records"

Write-Host "Creating table '$tableName' at $Endpoint..." -ForegroundColor Cyan

$existingTables = aws dynamodb list-tables `
    --endpoint-url $Endpoint `
    --region us-east-1 `
    --output json `
    --no-cli-pager 2>$null | ConvertFrom-Json

if ($existingTables.TableNames -contains $tableName) {
    Write-Host "Table '$tableName' already exists, skipping." -ForegroundColor Yellow
    exit 0
}

aws dynamodb create-table `
    --table-name $tableName `
    --attribute-definitions AttributeName=recordId,AttributeType=S `
    --key-schema AttributeName=recordId,KeyType=HASH `
    --billing-mode PAY_PER_REQUEST `
    --endpoint-url $Endpoint `
    --region us-east-1 `
    --no-cli-pager

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Failed to create table '$tableName'" -ForegroundColor Red
    exit 1
}

Write-Host "Table '$tableName' created successfully." -ForegroundColor Green
