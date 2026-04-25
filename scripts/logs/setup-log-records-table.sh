#!/usr/bin/env bash
set -euo pipefail

# Dummy credentials required by AWS CLI even for DynamoDB Local (no real AWS account needed)
export AWS_ACCESS_KEY_ID=dummy
export AWS_SECRET_ACCESS_KEY=dummy
export AWS_DEFAULT_REGION=us-east-1

ENDPOINT="${1:-http://localhost:8000}"
TABLE_NAME="log_records"

echo "Creating table '$TABLE_NAME' at $ENDPOINT..."

EXISTING=$(aws dynamodb list-tables \
  --endpoint-url "$ENDPOINT" \
  --region us-east-1 \
  --output text \
  --no-cli-pager \
  --query "TableNames" 2>/dev/null || true)

if echo "$EXISTING" | grep -qw "$TABLE_NAME"; then
  echo "Table '$TABLE_NAME' already exists, skipping."
  exit 0
fi

# Schema:
#   PK  date      (String) – YYYY-MM-DD, enables efficient Query by date
#   SK  recordId  (String) – unique per item within a day; timestamp is a regular attribute
aws dynamodb create-table \
  --table-name "$TABLE_NAME" \
  --attribute-definitions \
      AttributeName=date,AttributeType=S \
      AttributeName=recordId,AttributeType=S \
  --key-schema \
      AttributeName=date,KeyType=HASH \
      AttributeName=recordId,KeyType=RANGE \
  --billing-mode PAY_PER_REQUEST \
  --endpoint-url "$ENDPOINT" \
  --region us-east-1 \
  --no-cli-pager

echo "Table '$TABLE_NAME' created successfully."



