#!/usr/bin/env bash
set -euo pipefail

# Dummy credentials required by AWS CLI even for DynamoDB Local (no real AWS account needed)
export AWS_ACCESS_KEY_ID=dummy
export AWS_SECRET_ACCESS_KEY=dummy
export AWS_DEFAULT_REGION=us-east-1

ENDPOINT="${1:-http://localhost:8000}"
TABLE_NAME="log_records"

# Resolve today and yesterday as actual YYYY-MM-DD strings before any DynamoDB calls.
# macOS uses -v-1d; Linux/GNU uses -d yesterday — try macOS first, fall back to GNU.
TODAY=$(date -u +%Y-%m-%d)
YESTERDAY=$(date -u -v-1d +%Y-%m-%d 2>/dev/null || date -u -d 'yesterday' +%Y-%m-%d)

echo "Populating '$TABLE_NAME' with sample data at $ENDPOINT..."
echo "  today     = $TODAY"
echo "  yesterday = $YESTERDAY"

# Always overwrites — used for records that changed (e.g. added stackTrace)
force_put_item() {
  local record_id="$1"
  local item="$2"
  aws dynamodb put-item \
    --table-name "$TABLE_NAME" \
    --item "$item" \
    --endpoint-url "$ENDPOINT" \
    --region us-east-1 \
    --no-cli-pager
  echo "Upserted record '$record_id'."
}

put_item_if_missing() {
  local record_id="$1"
  local date_val="$2"
  local item="$3"

  EXISTING=$(aws dynamodb get-item \
    --table-name "$TABLE_NAME" \
    --key "{\"date\":{\"S\":\"$date_val\"},\"recordId\":{\"S\":\"$record_id\"}}" \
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

# ── Static historical records (2026-04-15) ────────────────────────────────────

force_put_item "rec-001" '{
  "recordId":     {"S": "rec-001"},
  "date":         {"S": "2026-04-15"},
  "timestamp":    {"S": "2026-04-15T10:00:00Z"},
  "source":       {"S": "auth-service"},
  "severity":     {"S": "ERROR"},
  "eventDetails": {"M": {
    "action":    {"S": "USER_LOGIN_FAILED"},
    "userId":    {"S": "user-42"},
    "ipAddress": {"S": "192.168.1.1"},
    "reason":    {"S": "Invalid credentials"}
  }},
  "stackTrace": {"S": "com.example.auth.AuthenticationException: Invalid credentials for user user-42\n\tat com.example.auth.AuthService.authenticate(AuthService.java:84)\n\tat com.example.auth.LoginController.login(LoginController.java:52)\n\tat org.springframework.web.servlet.DispatcherServlet.doDispatch(DispatcherServlet.java:1067)\n\tat java.base/java.lang.Thread.run(Thread.java:834)"}
}'

put_item_if_missing "rec-002" "2026-04-15" '{
  "recordId":     {"S": "rec-002"},
  "date":         {"S": "2026-04-15"},
  "timestamp":    {"S": "2026-04-15T10:01:30Z"},
  "source":       {"S": "auth-service"},
  "severity":     {"S": "INFO"},
  "eventDetails": {"M": {
    "action":    {"S": "USER_LOGIN_SUCCESS"},
    "userId":    {"S": "user-42"},
    "ipAddress": {"S": "192.168.1.1"}
  }}
}'

force_put_item "rec-003" '{
  "recordId":     {"S": "rec-003"},
  "date":         {"S": "2026-04-15"},
  "timestamp":    {"S": "2026-04-15T10:05:00Z"},
  "source":       {"S": "payment-service"},
  "severity":     {"S": "ERROR"},
  "eventDetails": {"M": {
    "action":    {"S": "PAYMENT_PROCESSING_FAILED"},
    "orderId":   {"S": "order-789"},
    "amount":    {"S": "149.99"},
    "errorCode": {"S": "INSUFFICIENT_FUNDS"}
  }},
  "stackTrace": {"S": "com.example.payment.PaymentException: Insufficient funds for order order-789\n\tat com.example.payment.PaymentProcessor.charge(PaymentProcessor.java:121)\n\tat com.example.payment.OrderService.processPayment(OrderService.java:67)\n\tat com.example.payment.PaymentController.pay(PaymentController.java:38)\n\tat java.base/java.lang.Thread.run(Thread.java:834)"}
}'

# ── Yesterday's records (dynamic) ────────────────────────────────────────────

force_put_item "rec-yesterday-001" "{
  \"recordId\":     {\"S\": \"rec-yesterday-001\"},
  \"date\":         {\"S\": \"${YESTERDAY}\"},
  \"timestamp\":    {\"S\": \"${YESTERDAY}T08:15:00Z\"},
  \"source\":       {\"S\": \"api-gateway\"},
  \"severity\":     {\"S\": \"ERROR\"},
  \"eventDetails\": {\"M\": {
    \"action\":     {\"S\": \"REQUEST_TIMEOUT\"},
    \"endpoint\":   {\"S\": \"/api/orders\"},
    \"durationMs\": {\"S\": \"30042\"},
    \"reason\":     {\"S\": \"Upstream service did not respond in time\"}
  }},
  \"stackTrace\": {\"S\": \"java.util.concurrent.TimeoutException: Read timed out after 30000ms\n\tat com.example.gateway.HttpClient.get(HttpClient.java:203)\n\tat com.example.gateway.ProxyHandler.forward(ProxyHandler.java:88)\n\tat com.example.gateway.GatewayFilter.apply(GatewayFilter.java:61)\n\tat java.base/java.lang.Thread.run(Thread.java:834)\"}
}"

force_put_item "rec-yesterday-002" "{
  \"recordId\":     {\"S\": \"rec-yesterday-002\"},
  \"date\":         {\"S\": \"${YESTERDAY}\"},
  \"timestamp\":    {\"S\": \"${YESTERDAY}T08:16:45Z\"},
  \"source\":       {\"S\": \"order-service\"},
  \"severity\":     {\"S\": \"ERROR\"},
  \"eventDetails\": {\"M\": {
    \"action\":     {\"S\": \"DB_CONNECTION_LOST\"},
    \"host\":       {\"S\": \"db-primary.internal\"},
    \"retries\":    {\"S\": \"3\"},
    \"reason\":     {\"S\": \"Connection pool exhausted\"}
  }},
  \"stackTrace\": {\"S\": \"com.example.db.ConnectionPoolExhaustedException: No available connections (pool size=10, waited=5000ms)\n\tat com.example.db.ConnectionPool.acquire(ConnectionPool.java:156)\n\tat com.example.db.Repository.executeQuery(Repository.java:74)\n\tat com.example.order.OrderRepository.save(OrderRepository.java:43)\n\tat com.example.order.OrderService.createOrder(OrderService.java:112)\n\tat java.base/java.lang.Thread.run(Thread.java:834)\"}
}"

put_item_if_missing "rec-yesterday-003" "${YESTERDAY}" "{
  \"recordId\":     {\"S\": \"rec-yesterday-003\"},
  \"date\":         {\"S\": \"${YESTERDAY}\"},
  \"timestamp\":    {\"S\": \"${YESTERDAY}T08:30:00Z\"},
  \"source\":       {\"S\": \"order-service\"},
  \"severity\":     {\"S\": \"INFO\"},
  \"eventDetails\": {\"M\": {
    \"action\":     {\"S\": \"DB_CONNECTION_RESTORED\"},
    \"host\":       {\"S\": \"db-primary.internal\"},
    \"note\":       {\"S\": \"Reconnected after pool resize\"}
  }}
}"

# ── Today's records (dynamic) ─────────────────────────────────────────────────

put_item_if_missing "rec-today-001" "${TODAY}" "{
  \"recordId\":     {\"S\": \"rec-today-001\"},
  \"date\":         {\"S\": \"${TODAY}\"},
  \"timestamp\":    {\"S\": \"${TODAY}T06:00:00Z\"},
  \"source\":       {\"S\": \"auth-service\"},
  \"severity\":     {\"S\": \"WARN\"},
  \"eventDetails\": {\"M\": {
    \"action\":     {\"S\": \"RATE_LIMIT_APPROACHING\"},
    \"userId\":     {\"S\": \"user-99\"},
    \"requests\":   {\"S\": \"950\"},
    \"limit\":      {\"S\": \"1000\"},
    \"window\":     {\"S\": \"1h\"}
  }}
}"

put_item_if_missing "rec-today-002" "${TODAY}" "{
  \"recordId\":     {\"S\": \"rec-today-002\"},
  \"date\":         {\"S\": \"${TODAY}\"},
  \"timestamp\":    {\"S\": \"${TODAY}T07:45:00Z\"},
  \"source\":       {\"S\": \"payment-service\"},
  \"severity\":     {\"S\": \"INFO\"},
  \"eventDetails\": {\"M\": {
    \"action\":     {\"S\": \"PAYMENT_SUCCESS\"},
    \"orderId\":    {\"S\": \"order-812\"},
    \"amount\":     {\"S\": \"59.99\"}
  }}
}"

echo "Sample data population completed."

