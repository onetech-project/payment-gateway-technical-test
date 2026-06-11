# Manjo Payment Gateway — QRIS Technical Test

Implementation of the PT Manjo Teknologi Indonesia full-stack test: a **BI-SNAP-style
QRIS payment flow** with a Spring Boot backend, PostgreSQL, and a single Expo codebase
serving the **Merchant Status Tracker** on Web, iOS, and Android.

| Layer | Tech |
|---|---|
| Database | PostgreSQL 16 (Flyway migrations) |
| Backend | Java 21, Spring Boot 3.3 (Maven) |
| Frontend | Expo SDK 51 (expo-router, react-native-web) — Web / iOS / Android from one codebase |
| Dev env | Dev Container (Docker Compose: Postgres + Java + Node) |

## How the test maps to this repo

| Spec task | Endpoint / artifact | Status |
|---|---|---|
| **1A** Generate QR MPM | `POST /api/v1/qr/generate` — signature→401, amount≤0→400, persists txn, returns dummy `qrContent` + `referenceNo` (`2004700`) | ✅ |
| **1B** QR Payment callback | `POST /api/v1/qr/payment` — signature→401, unknown ref→404, updates `status` + `paidDate` (`2005100`) | ✅ |
| **3rd API** Payment Notification | Outbound signed callback to the merchant on settlement; demo receiver `POST /api/v1/qr/notify-sink` | ✅ |
| **2B** Merchant Status Tracker | Expo Web table + Mobile list, filter form, loading + error ("Transaksi Tidak Ditemukan") states; backed by `GET /api/v1/qr/transactions[/{referenceNo}]` | ✅ |
| Security | Simulated SNAP **HMAC-SHA256** signature on both write endpoints | ✅ |
| Testing | JUnit unit tests + **Testcontainers** integration tests (10/10 green) | ✅ |

## Project structure

```
.devcontainer/      # Docker Compose dev environment (db + app)
backend/            # Spring Boot service (see backend/src/main/java/id/co/manjo/paymentgateway)
frontend/           # Expo app (app/ = expo-router screens, src/ = api/components/hooks/theme)
docs/manjo.http     # Ready-to-run request collection
tools/sign.mjs      # SNAP signature generator (prints a ready curl command)
```

## Quick start

### Option A — Dev Container (recommended, zero local setup)

Open the folder in VS Code → **Reopen in Container**. Postgres starts automatically and
dependencies are fetched. Then, in two terminals:

```bash
# Terminal 1 — backend (Postgres host is the compose service "db")
cd backend && ./mvnw spring-boot:run

# Terminal 2 — frontend
cd frontend && npx expo start --web      # or press a / i for Android / iOS
```

### Option B — Local (Docker + JDK 21 + Node 20)

```bash
# 1. Start PostgreSQL
docker compose -f .devcontainer/docker-compose.yml up -d db

# 2. Backend  →  http://localhost:8080  (Swagger UI at /swagger-ui/index.html)
cd backend
DB_HOST=localhost ./mvnw spring-boot:run

# 3. Frontend  →  http://localhost:8081
cd frontend
npm install
npx expo start --web
```

The frontend reads `EXPO_PUBLIC_API_BASE_URL` (default `http://localhost:8080`). For a
physical device, copy `.env.example` to `.env` and set your machine's LAN IP.

**CORS:** the API allows the Expo Web/Metro dev origins by default. If your web app runs on
a different origin, set `MANJO_CORS_ORIGINS` (comma-separated) on the backend — e.g.
`MANJO_CORS_ORIGINS=http://localhost:8081,http://localhost:19006`.

## Signature recipe (simulated SNAP)

Both write endpoints require `X-TIMESTAMP` and `X-SIGNATURE` headers:

```
stringToSign = METHOD + ":" + relativeUrl + ":" + lowerHex(SHA-256(minify(body))) + ":" + X-TIMESTAMP
X-SIGNATURE  = base64( HMAC-SHA256(stringToSign, clientSecret) )      # default secret: manjo-super-secret-key
```

Generate a valid request (prints a ready-to-run curl):

```bash
node tools/sign.mjs POST /api/v1/qr/generate \
  '{"partnerReferenceNo":"DIRECT-API-NMS-demo1","merchantId":"EP27842182","amount":{"value":"10000.00","currency":"IDR"}}'
```

Read endpoints (`GET /api/v1/qr/transactions...`) are unsigned. See [docs/manjo.http](docs/manjo.http)
for the full collection.

## Tests

```bash
cd backend && ./mvnw test          # 4 unit (signature) + 6 Testcontainers integration = 10
```

Integration tests spin up a real PostgreSQL via Testcontainers (Docker required). If the
host daemon is newer than the bundled client, the Docker API version is pinned via
`-Ddocker.api.version=1.43` (already defaulted in `pom.xml`; override if needed).

## Verified end-to-end

`generate` → `2004700` + row persisted · `payment` → `2005100` + status `PAID`/`paidDate`
set + outbound notification received at the sink · amount 0 → `400` · bad signature → `401`
· unknown ref → `404` · Swagger UI + OpenAPI live. See [docs/API.md](docs/API.md) for the
full request/response reference.
