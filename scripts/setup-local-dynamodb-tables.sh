#!/usr/bin/env bash
set -euo pipefail

ENDPOINT="${1:-http://localhost:8000}"

echo "========================================"
echo "Setting up DynamoDB tables at $ENDPOINT"
echo "========================================"

bash "$(dirname "$0")/logs/setup-log-records-table.sh" "$ENDPOINT"

echo "========================================"
echo "All DynamoDB table setup completed successfully!"
echo "========================================"

