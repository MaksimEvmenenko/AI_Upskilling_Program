#!/usr/bin/env bash
set -euo pipefail

ENDPOINT="${1:-http://localhost:8000}"

echo "========================================"
echo "Populating DynamoDB tables at $ENDPOINT"
echo "========================================"

bash "$(dirname "$0")/logs/populate-log-records-data.sh" "$ENDPOINT"

echo "========================================"
echo "All DynamoDB data population completed successfully!"
echo "========================================"

