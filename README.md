# ClashCube (Full Stack)

## Quick start (Docker Compose)

From the repo root:

```bash
cp .env.example .env
docker compose up --build
```

Open:
- Frontend: `http://localhost:${FRONTEND_PORT:-3000}`
- Backend health: `http://localhost:${BACKEND_PORT:-8080}/api/health`
- Swagger: `http://localhost:${BACKEND_PORT:-8080}/swagger-ui`

## Key environment variables

- **`APP_JWT_SECRET`**: JWT signing secret (must be long and random in production).
- **`APP_SHIP_TOKEN`**: Token for the shipping admin API (sent via `X-Ship-Token`).
- **`VITE_API_BASE_URL`**: Frontend API base URL (build-time).

If ports are already in use, edit `.env`:
- `BACKEND_PORT=8081`
- `FRONTEND_PORT=3001`

## Security checklist (before going online)

- **Never expose MySQL to the public internet** (the compose file does not publish port 3306 by default).
- **Change secrets**:
  - Set a strong `APP_JWT_SECRET` (long random string).
  - Set a strong `APP_SHIP_TOKEN` and treat it like an admin credential.
- **Frontend env is public**: anything under `VITE_*` is bundled into browser assets. Do not put secrets there.
- **CORS**: lock down allowed origins for your real domain(s).

## Shipping admin API (dev)

After an order is paid (mock webhook), ship it:

```bash
curl -s -X POST http://localhost:8080/api/fulfillment/ship \
  -H 'Content-Type: application/json' \
  -H 'X-Ship-Token: dev-ship-token' \
  -d '{"orderId":1,"carrier":"顺丰","trackingNo":"SF1234567890"}'
```

## Admin smoke test

Run a minimal admin API smoke (health → login → me → dashboard/orders/payments/users/audit → ops):

```bash
# If backend isn't on 8080, set API_BASE (e.g. http://localhost:8081)
API_BASE=http://localhost:8081 \
ADMIN_EMAIL='admin@example.com' \
ADMIN_PASSWORD='YourPassword' \
bash scripts/smoke-admin.sh
```

Optional: auto-bootstrap admin (best-effort; ignored if already bootstrapped):

```bash
API_BASE=http://localhost:8081 \
ADMIN_BOOTSTRAP_TOKEN='dev-admin-bootstrap-token' \
ADMIN_EMAIL='admin@example.com' \
ADMIN_PASSWORD='YourPassword' \
bash scripts/smoke-admin.sh
```

## Repo layout

- Frontend: `clashcube_website/` (Vite + React)
- Backend: `clashcube-backend/` (Spring Boot + MySQL + Flyway)
- Mini Program release checklist: `docs/MINIAPP_RELEASE_CHECKLIST.md`
