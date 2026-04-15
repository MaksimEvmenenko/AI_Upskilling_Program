param(
    [string]$Endpoint = "http://localhost:8000"
)

$ErrorActionPreference = "Stop"

$tableName = "log_records"

Write-Host "Populating '$tableName' with sample data at $Endpoint..." -ForegroundColor Cyan

$records = @(
    @{
        recordId      = @{ S = "rec-001" }
        timestamp     = @{ S = "2026-04-15T10:00:00Z" }
        source        = @{ S = "auth-service" }
        severity      = @{ S = "ERROR" }
        eventDetails  = @{ M = @{
            action    = @{ S = "USER_LOGIN_FAILED" }
            userId    = @{ S = "user-42" }
            ipAddress = @{ S = "192.168.1.1" }
            reason    = @{ S = "Invalid credentials" }
        }}
    },
    @{
        recordId      = @{ S = "rec-002" }
        timestamp     = @{ S = "2026-04-15T10:01:30Z" }
        source        = @{ S = "auth-service" }
        severity      = @{ S = "INFO" }
        eventDetails  = @{ M = @{
            action    = @{ S = "USER_LOGIN_SUCCESS" }
            userId    = @{ S = "user-42" }
            ipAddress = @{ S = "192.168.1.1" }
        }}
    },
    @{
        recordId      = @{ S = "rec-003" }
        timestamp     = @{ S = "2026-04-15T10:05:00Z" }
        source        = @{ S = "payment-service" }
        severity      = @{ S = "ERROR" }
        eventDetails  = @{ M = @{
            action      = @{ S = "PAYMENT_PROCESSING_FAILED" }
            orderId     = @{ S = "order-789" }
            amount      = @{ S = "149.99" }
            errorCode   = @{ S = "INSUFFICIENT_FUNDS" }
        }}
    }
)

foreach ($record in $records) {
    $item = $record | ConvertTo-Json -Depth 10 -Compress

    $existingItem = aws dynamodb get-item `
        --table-name $tableName `
        --key "{""recordId"":{""S"":""$($record.recordId.S)""}}" `
        --endpoint-url $Endpoint `
        --region us-east-1 `
        --no-cli-pager 2>$null | ConvertFrom-Json

    if ($existingItem.Item) {
        Write-Host "Record '$($record.recordId.S)' already exists, skipping." -ForegroundColor Yellow
        continue
    }

    aws dynamodb put-item `
        --table-name $tableName `
        --item $item `
        --endpoint-url $Endpoint `
        --region us-east-1 `
        --no-cli-pager

    if ($LASTEXITCODE -ne 0) {
        Write-Host "ERROR: Failed to insert record '$($record.recordId.S)'" -ForegroundColor Red
        exit 1
    }

    Write-Host "Inserted record '$($record.recordId.S)'." -ForegroundColor Green
}

Write-Host "Sample data population completed." -ForegroundColor Green
