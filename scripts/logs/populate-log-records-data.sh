#!/usr/bin/env bash
set -euo pipefail

# Dummy credentials required by AWS CLI even for DynamoDB Local (no real AWS account needed)
export AWS_ACCESS_KEY_ID=dummy
export AWS_SECRET_ACCESS_KEY=dummy
export AWS_DEFAULT_REGION=us-east-1

ENDPOINT="${1:-http://localhost:8000}"
TABLE_NAME="log_records"

echo "Populating '$TABLE_NAME' with sample data at $ENDPOINT..."

put_item_if_missing() {
  local record_id="$1"
  local item="$2"

  EXISTING=$(aws dynamodb get-item \
    --table-name "$TABLE_NAME" \
    --key "{\"recordId\":{\"S\":\"$record_id\"}}" \
    --endpoint-url "$ENDPOINT" \
    --region us-east-1 \
    --no-cli-pager \
    --output text 2>/dev/null || true)

  if [ -n "$EXISTING" ]; then
    echo "Record '$record_id' already exists, skipping."
    return
  fi

  aws dynamodb put-item \
    --table-name "$TABLE_NAME" \
    --item "$item" \
    --endpoint-url "$ENDPOINT" \
    --region us-east-1 \
    --no-cli-pager

  echo "Inserted record '$record_id'."
}

put_item_if_missing "rec-001" '{
  "recordId":     {"S": "rec-001"},
  "timestamp":    {"S": "2026-04-15T10:00:00Z"},
  "source":       {"S": "auth-service"},
  "severity":     {"S": "ERROR"},
  "eventDetails": {"M": {
    "action":    {"S": "USER_LOGIN_FAILED"},
    "userId":    {"S": "user-42"},
    "ipAddress": {"S": "192.168.1.1"},
    "reason":    {"S": "Invalid credentials"}
  }}
}'

put_item_if_missing "rec-002" '{
  "recordId":     {"S": "rec-002"},
  "timestamp":    {"S": "2026-04-15T10:01:30Z"},
  "source":       {"S": "auth-service"},
  "severity":     {"S": "INFO"},
  "eventDetails": {"M": {
    "action":    {"S": "USER_LOGIN_SUCCESS"},
    "userId":    {"S": "user-42"},
    "ipAddress": {"S": "192.168.1.1"}
  }}
}'

put_item_if_missing "rec-003" '{
  "recordId":     {"S": "rec-003"},
  "timestamp":    {"S": "2026-04-15T10:05:00Z"},
  "source":       {"S": "payment-service"},
  "severity":     {"S": "ERROR"},
  "eventDetails": {"M": {
    "action":    {"S": "PAYMENT_PROCESSING_FAILED"},
    "orderId":   {"S": "order-789"},
    "amount":    {"S": "149.99"},
    "errorCode": {"S": "INSUFFICIENT_FUNDS"}
  }}
}'

echo "Sample data population completed."

