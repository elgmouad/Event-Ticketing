#!/usr/bin/env bash
# Checks a running local environment started with compose.yaml and compose.dev.yaml.
# Requires curl and python3.
set -euo pipefail

export COMPOSE_FILE="${COMPOSE_FILE:-compose.yaml:compose.dev.yaml}"
WEB_URL="${WEB_URL:-http://127.0.0.1:8000}"
CONFIG_URL="${CONFIG_URL:-http://127.0.0.1:8888}"
EUREKA_URL="${EUREKA_URL:-http://127.0.0.1:8761}"
EXPECTED="API-GATEWAY AUTH-SERVICE BOOKING-SERVICE CONFIG-SERVICE EVENT-SERVICE PAYMENT-SERVICE"

fail() { echo "FAIL: $*" >&2; exit 1; }

# retry <seconds> <command...>
retry() {
  local deadline=$((SECONDS + $1))
  shift
  until "$@"; do
    [ "$SECONDS" -lt "$deadline" ] || return 1
    sleep 5
  done
}

registered() {
  local up
  up=$(curl -fsS -H 'Accept: application/json' "$EUREKA_URL/eureka/apps" | python3 -c '
import json, sys
apps = json.load(sys.stdin)["applications"]["application"]
print(" ".join(sorted(a["name"] for a in apps if any(i["status"] == "UP" for i in a["instance"]))))') || return 1
  [ "$up" = "$EXPECTED" ]
}

# A forwarded request to a missing endpoint returns 404. Without an available instance it returns 503.
forwarded() {
  [ "$(curl -s -o /dev/null -w '%{http_code}' "$WEB_URL$1")" = "$2" ]
}

database() {
  docker compose exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$1" -Atc "$2"' sh "$1" "$2"
}

echo "1. Web application"
curl -fsS "$WEB_URL/healthz" > /dev/null || fail "web health check"
curl -fsS "$WEB_URL/" | grep -q '<app-root' || fail "web page"

echo "2. Configuration served from the Git repository"
curl -fsS "$CONFIG_URL/auth-service/default" | grep -q 'application.yml' || fail "configuration not served"

echo "3. Registration in the service registry"
retry 180 registered || fail "expected these services to be UP: $EXPECTED"

echo "4. Routing through web application and gateway"
# auth-service asks for a token before it looks for the endpoint.
retry 90 forwarded /api/v1/auth/smoke 401 || fail "/api/v1/auth/smoke is not forwarded to a service"
# The public catalogue answers, and an unknown event is answered by event-service with 404.
retry 90 forwarded /api/v1/events 200 || fail "the catalogue is not available"
retry 90 forwarded /api/v1/events/00000000-0000-0000-0000-000000000000 404 || fail "events are not forwarded"
# booking-service asks for a token before it looks for the endpoint.
for path in /api/v1/bookings /api/v1/organizer/events/1/sales; do
  retry 90 forwarded "$path" 401 || fail "$path is not forwarded to a service"
done

echo "5. Registration and sign in"
register() {
  curl -s -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' \
    -d "{\"name\":\"Smoke Test\",\"email\":\"$1\",\"password\":\"smoke-test-password\"}" \
    "$WEB_URL/api/v1/auth/register"
}
email="smoke-$(date +%s)@demo.test"
[ "$(register "$email")" = "201" ] || fail "registration"
[ "$(register "$email")" = "409" ] || fail "a duplicate email must be refused"
token=$(curl -fsS -H 'Content-Type: application/json' \
  -d "{\"email\":\"$email\",\"password\":\"smoke-test-password\"}" "$WEB_URL/api/v1/auth/login" |
  python3 -c 'import json, sys; print(json.load(sys.stdin)["accessToken"])') || fail "sign in"
curl -fsS -H "Authorization: Bearer $token" "$WEB_URL/api/v1/auth/me" | grep -q "$email" || fail "own account"

echo "6. One database per service"
for name in auth event booking payment; do
  owner=$(database postgres "select pg_get_userbyid(datdba) from pg_database where datname = '${name}_db'")
  [ "$owner" = "${name}_user" ] || fail "database ${name}_db"
done

echo "7. Data survives the replacement of the database container"
database auth_db "create table smoke_persistence (id int); insert into smoke_persistence values (42)" > /dev/null
docker compose rm -sf postgres > /dev/null
docker compose up -d --wait postgres > /dev/null
[ "$(database auth_db 'select id from smoke_persistence')" = "42" ] || fail "data was lost"
database auth_db "drop table smoke_persistence" > /dev/null

echo "All smoke tests passed."
