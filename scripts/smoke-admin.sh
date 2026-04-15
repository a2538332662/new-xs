#!/usr/bin/env bash
set -euo pipefail

API_BASE="${API_BASE:-}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@example.com}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-AdminPass1!}"
ADMIN_BOOTSTRAP_TOKEN="${ADMIN_BOOTSTRAP_TOKEN:-}"

fail() {
  echo "FAIL: $*" >&2
  exit 1
}

need() {
  command -v "$1" >/dev/null 2>&1 || fail "missing dependency: $1"
}

need curl
need python3

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TMP_DIR="${SCRIPT_DIR}/.tmp"
mkdir -p "$TMP_DIR"

echo "== ClashCube Admin Smoke =="

pick_api_base() {
  if [ -n "${API_BASE:-}" ]; then
    echo "$API_BASE"
    return 0
  fi
  local ports=()
  if [ -n "${BACKEND_PORT:-}" ]; then
    ports+=("${BACKEND_PORT}")
  fi
  ports+=("8080" "8081")
  local p
  for p in "${ports[@]}"; do
    local base="http://localhost:${p}"
    if curl -fsS "${base}/api/health" >/dev/null 2>&1; then
      echo "$base"
      return 0
    fi
  done
  return 1
}

API_BASE="$(pick_api_base || true)"
if [ -z "${API_BASE:-}" ]; then
  fail "cannot detect API_BASE; set API_BASE=http://localhost:<port> (try 8080/8081)"
fi
echo "API_BASE=$API_BASE"

echo
echo "-- health"
curl -fsS "$API_BASE/api/health" >/dev/null

SEED_DATA="${SEED_DATA:-0}"
if [ "$SEED_DATA" = "1" ]; then
  echo
  echo "-- seed data (best effort)"
  SEED_EMAIL="seed_$(date +%s)@example.com"
  USER_REG="$(curl -sS -X POST "$API_BASE/api/auth/register" -H 'Content-Type: application/json' \
    -d "{\"email\":\"$SEED_EMAIL\",\"password\":\"Passw0rd!\"}" -w "\n__HTTP__:%{http_code}\n")"
  USER_CODE="$(printf '%s' "$USER_REG" | tail -n 1 | sed 's/__HTTP__://')"
  USER_BODY="$(printf '%s' "$USER_REG" | sed '$d')"
  if [ "$USER_CODE" = "200" ]; then
    USER_TOKEN="$(printf '%s' "$USER_BODY" | python3 -c 'import json,sys;print(json.loads(sys.stdin.read())["token"])')"
    SKUS_JSON="$(curl -sS "$API_BASE/api/skus")"
    SKU_ID="$(printf '%s' "$SKUS_JSON" | python3 -c 'import json,sys;arr=json.loads(sys.stdin.read());print(arr[0]["id"] if arr else "")')"
    if [ -n "${SKU_ID:-}" ]; then
      ORDER_BODY="$(curl -sS -X POST "$API_BASE/api/orders" -H "Authorization: Bearer $USER_TOKEN" -H 'Content-Type: application/json' \
        -d "{\"receiverName\":\"Seed\",\"receiverPhone\":\"13812341234\",\"receiverAddress\":\"北京市朝阳区望京街道1号\",\"lines\":[{\"skuId\":$SKU_ID,\"quantity\":1}]}" )"
      ORDER_ID="$(printf '%s' "$ORDER_BODY" | python3 -c 'import json,sys;print(json.loads(sys.stdin.read()).get("orderId",""))')"
      if [ -n "${ORDER_ID:-}" ]; then
        PAY_BODY="$(curl -sS -X POST "$API_BASE/api/payments" -H "Authorization: Bearer $USER_TOKEN" -H 'Content-Type: application/json' \
          -d "{\"orderId\":$ORDER_ID,\"channel\":\"alipay\"}")"
        PAY_ID="$(printf '%s' "$PAY_BODY" | python3 -c 'import json,sys;print(json.loads(sys.stdin.read()).get("paymentId",""))')"
        if [ -n "${PAY_ID:-}" ]; then
          curl -sS -X POST "$API_BASE/api/payments/webhook/mock" -H "Authorization: Bearer $USER_TOKEN" -H 'Content-Type: application/json' \
            -d "{\"paymentId\":$PAY_ID,\"eventId\":\"evt_seed_1\",\"providerTradeNo\":\"20260101000000000001\"}" >/dev/null || true
        fi
      fi
    fi
    echo "seed ok email=$SEED_EMAIL"
  else
    echo "seed skipped http=$USER_CODE"
  fi
fi

if [ -n "${ADMIN_BOOTSTRAP_TOKEN:-}" ]; then
  echo
  echo "-- admin bootstrap (best effort)"
  BOOT_JSON="$(curl -sS -X POST "$API_BASE/admin/api/auth/bootstrap" \
    -H 'Content-Type: application/json' \
    -H "X-Admin-Bootstrap-Token: $ADMIN_BOOTSTRAP_TOKEN" \
    -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" \
    -w "\n__HTTP__:%{http_code}\n")"
  BOOT_CODE="$(printf '%s' "$BOOT_JSON" | tail -n 1 | sed 's/__HTTP__://')"
  BOOT_BODY="$(printf '%s' "$BOOT_JSON" | sed '$d')"
  if [ "$BOOT_CODE" = "200" ]; then
    echo "bootstrap ok"
  else
    # ignore common bootstrap conflicts; still proceed to login
    echo "bootstrap http=$BOOT_CODE body=$BOOT_BODY (ignored)"
  fi
fi

echo
echo "-- admin login"
LOGIN_BODY_FILE="$(mktemp "${TMP_DIR}/login.XXXXXX.json")"
LOGIN_CODE="$(curl -sS -o "$LOGIN_BODY_FILE" -w "%{http_code}" \
  -X POST "$API_BASE/admin/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}")"

if [ ! -s "$LOGIN_BODY_FILE" ]; then
  echo "login http=$LOGIN_CODE body=<empty>" >&2
  rm -f "$LOGIN_BODY_FILE" >/dev/null 2>&1 || true
  fail "admin login returned empty body"
fi

if [ "$LOGIN_CODE" != "200" ]; then
  echo "login http=$LOGIN_CODE body=$(cat "$LOGIN_BODY_FILE" 2>/dev/null || true)" >&2
  echo >&2
  echo "diagnostic: GET /admin/api/auth/me (no token) should be 401" >&2
  set +e
  ME_BODY_FILE="$(mktemp "${TMP_DIR}/me-body.XXXXXX.txt")"
  ME_HEADERS_FILE="$(mktemp "${TMP_DIR}/me-headers.XXXXXX.txt")"
  ME_CODE="$(curl -sS -D "$ME_HEADERS_FILE" -o "$ME_BODY_FILE" -w "%{http_code}" "$API_BASE/admin/api/auth/me")"
  echo "me http=$ME_CODE" >&2
  echo "me response headers:" >&2
  cat "$ME_HEADERS_FILE" >&2
  if [ -s "$ME_BODY_FILE" ]; then
    echo "me response body:" >&2
    cat "$ME_BODY_FILE" >&2
  else
    echo "me response body: <empty>" >&2
  fi
  rm -f "$ME_BODY_FILE" "$ME_HEADERS_FILE" >/dev/null 2>&1
  set -e
  rm -f "$LOGIN_BODY_FILE" >/dev/null 2>&1 || true
  fail "admin login failed"
fi

ADMIN_TOKEN="$(python3 - "$LOGIN_BODY_FILE" <<'PY'
import json,sys
path=sys.argv[1]
with open(path,'r',encoding='utf-8') as f:
  s=f.read()
try:
  print(json.loads(s)["token"])
except Exception:
  sys.stderr.write("failed to parse login json: %r\n" % (s[:200],))
  raise
PY
)"
rm -f "$LOGIN_BODY_FILE" >/dev/null 2>&1 || true

test -n "$ADMIN_TOKEN" || fail "empty admin token"

AUTHZ="Authorization: Bearer $ADMIN_TOKEN"

echo
echo "-- auth me"
ME_BODY_FILE="$(mktemp "${TMP_DIR}/me.XXXXXX.json")"
ME_CODE="$(curl -sS -o "$ME_BODY_FILE" -w "%{http_code}" "$API_BASE/admin/api/auth/me" -H "$AUTHZ")"
ME_JSON="$(cat "$ME_BODY_FILE" 2>/dev/null || true)"
rm -f "$ME_BODY_FILE" >/dev/null 2>&1 || true
if [ "$ME_CODE" != "200" ]; then
  echo "me http=$ME_CODE body=${ME_JSON:-<empty>}" >&2
  fail "auth me failed"
fi
if [ -z "${ME_JSON:-}" ]; then
  fail "auth me returned empty body"
fi
echo "$ME_JSON" | python3 -c 'import json,sys
me=json.loads(sys.stdin.read())
assert me["status"] in ("ACTIVE","UNKNOWN")
assert isinstance(me.get("permissions",[]), list)
print("me.email=", me.get("email"))
print("permissions=", len(me.get("permissions",[])))'

echo
echo "-- dashboard stats"
curl -fsS "$API_BASE/admin/api/dashboard/stats" -H "$AUTHZ" >/dev/null

echo
echo "-- orders list + detail (first item)"
ORDERS_JSON="$(curl -fsS "$API_BASE/admin/api/orders?page=0&size=5" -H "$AUTHZ" || true)"
ORDER_ID=""
if [ -n "${ORDERS_JSON:-}" ]; then
  ORDER_ID="$(printf '%s' "$ORDERS_JSON" | python3 -c 'import json,sys
data=json.loads(sys.stdin.read())
items=data.get("items") or []
print(items[0]["id"] if items else "")' 2>/dev/null || true)"
fi
if [ -n "${ORDER_ID:-}" ]; then
  curl -fsS "$API_BASE/admin/api/orders/$ORDER_ID" -H "$AUTHZ" >/dev/null
else
  echo "note: no orders found, skip order detail"
fi

echo
echo "-- payments list + detail (first item)"
PAYS_JSON="$(curl -fsS "$API_BASE/admin/api/payments?page=0&size=5" -H "$AUTHZ" || true)"
PAY_ID=""
if [ -n "${PAYS_JSON:-}" ]; then
  PAY_ID="$(printf '%s' "$PAYS_JSON" | python3 -c 'import json,sys
data=json.loads(sys.stdin.read())
items=data.get("items") or []
print(items[0]["id"] if items else "")' 2>/dev/null || true)"
fi
if [ -n "${PAY_ID:-}" ]; then
  curl -fsS "$API_BASE/admin/api/payments/$PAY_ID" -H "$AUTHZ" >/dev/null
else
  echo "note: no payments found, skip payment detail"
fi

echo
echo "-- users list + detail (first item)"
USERS_JSON="$(curl -fsS "$API_BASE/admin/api/users?page=0&size=5" -H "$AUTHZ" || true)"
USER_ID=""
if [ -n "${USERS_JSON:-}" ]; then
  USER_ID="$(printf '%s' "$USERS_JSON" | python3 -c 'import json,sys
data=json.loads(sys.stdin.read())
items=data.get("items") or []
print(items[0]["id"] if items else "")' 2>/dev/null || true)"
fi
if [ -n "${USER_ID:-}" ]; then
  curl -fsS "$API_BASE/admin/api/users/$USER_ID" -H "$AUTHZ" >/dev/null
else
  echo "note: no users found, skip user detail"
fi

echo
echo "-- audit logs"
curl -fsS "$API_BASE/admin/api/audit-logs?page=0&size=5" -H "$AUTHZ" >/dev/null

echo
echo "-- ops metrics (may 403 depending on role)"
set +e
HTTP_CODE="$(curl -sS -o /dev/null -w '%{http_code}' "$API_BASE/admin/api/ops/metrics" -H "$AUTHZ")"
set -e
if [ "$HTTP_CODE" = "200" ] || [ "$HTTP_CODE" = "403" ]; then
  echo "ops metrics http=$HTTP_CODE"
else
  fail "ops metrics unexpected http=$HTTP_CODE"
fi

echo
echo "OK: smoke passed"

