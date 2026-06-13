# Payment Gateway Test — QRIS

Implementation of the Payment Gateway Test (full-stack assignment): a **BI-SNAP-style
QRIS payment flow** with a Spring Boot backend, PostgreSQL, and a single Expo codebase
serving the **Merchant Status Tracker** on Web, iOS, and Android. The tracker can also
**generate a QR** and **submit a payment** in-app, so the whole flow is exercisable from
the UI without Swagger or curl.

| Layer | Tech |
|---|---|
| Database | PostgreSQL 16 (Flyway migrations) |
| Backend | Java 21, Spring Boot 3.3 (Maven), springdoc OpenAPI/Swagger |
| Frontend | Expo SDK 51 (expo-router, react-native-web) — Web / iOS / Android from one codebase |
| Dev env | Dev Container (Docker Compose: Postgres + Java + Node) |

## Test case coverage

Every requirement from the assignment (Test Case Manjo) maps to a concrete piece of this
repo and a way to verify it. The three required APIs are **Generate QRIS**, **Query
Payment**, and **Payment Notification**.

### Tugas 1A — Generate QR MPM · Backend & Security (wajib)

| Requirement | Where | Verify |
|---|---|---|
| `POST /api/v1/qr/generate` returns a dummy QR payload + `responseCode 2004700` | `QrController` → `QrService` | `docs/api.http` §1A, or the **Generate QR** button in the app |
| Accepts `merchantId`, `amount`, `trxId`, `partnerReferenceNo` | `dto/GenerateQrRequest` + `dto/Amount` | — |
| Invalid signature → **401** and the transaction is **not** processed | `security/SignatureFilter` | `docs/api.http` §1A "bad signature" |
| `amount` ≤ 0 → **400 Bad Request** | `Amount` validation in `QrService` | `docs/api.http` §1A "amount = 0" |
| Persists `merchantId, amount, trxId, partnerReferenceNo, referenceNo, status, transactionDate, paidDate` | `entity/Transaction` + Flyway migration | `GET /api/v1/qr/transactions/{referenceNo}` |

### Tugas 1B — QR Payment callback · Backend & Security (wajib)

| Requirement | Where | Verify |
|---|---|---|
| `POST /api/v1/qr/payment` returns `responseCode 2005100` | `QrController` → `PaymentService` | `docs/api.http` §1B, or the **Pay** button in the app |
| Accepts `originalReferenceNo`, `amount`, `transactionStatusDesc` | `dto/PaymentRequest` | — |
| Invalid signature → **401** and the transaction is **not** processed | `security/SignatureFilter` | reuse a stale/garbage `X-SIGNATURE` |
| Unknown `reference_number` → **404 "Transaction Not Found"** | `PaymentService` | `docs/api.http` §1B "unknown reference" |
| Updates `status` (from the callback) and `paidDate` (paid time from the callback) | `PaymentService` | `GET /api/v1/qr/transactions/{referenceNo}` |

### 3rd API — Payment Notification (outbound callback)

| Requirement | Where | Verify |
|---|---|---|
| On settlement, send a **signed** callback with the transaction result | `service/NotificationService` | watch the backend log after a payment |
| Bundled demo receiver | `POST /api/v1/qr/notify-sink` (`NotificationSinkController`) | logs each notification, returns `2005200` |

### Tugas 2B — Merchant Status Tracker · Frontend

| Requirement | Where | Verify |
|---|---|---|
| Query page with input fields for `merchantId`, `trxId`, `partnerReferenceNo`, `referenceNo`, `status`, `transactionDate`, `paidDate` | `app/index.tsx` (filter panel; the five less-used fields sit under **More filters**) | open the app and filter |
| Web (table) **and** Mobile (list) from one codebase | `components/TransactionTable` (wide) / `components/TransactionCard` (narrow) | resize the window |
| View **and test** transactions / payment status in real time | React Query + in-app **Generate QR** / **Pay** actions (cache auto-refreshes) | generate → pay → row flips to SUCCESS |
| Loading state + error state — **"Transaksi Tidak Ditemukan"** for 404 | `app/index.tsx` results + `app/[referenceNo].tsx` | search an unknown reference |

### Security & Testing

| Requirement | Where | Verify |
|---|---|---|
| Simulated SNAP **HMAC-SHA256** signature on both write endpoints | `security/SignatureService` + `SignatureFilter` | see *Signature recipe* below |
| Automated tests | `backend/src/test` — 4 signature unit + 19 Testcontainers integration = **23 green** | `cd backend && ./mvnw test` |

## Project structure

```
.devcontainer/      # Docker Compose dev environment (db + app)
backend/            # Spring Boot service (com.example.paymentgateway)
frontend/           # Expo app (app/ = expo-router screens, src/ = api/components/hooks/theme)
docs/API.md         # Full request/response reference
docs/api.http       # Ready-to-run request collection (REST Client / IntelliJ HTTP)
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

The frontend reads `EXPO_PUBLIC_API_BASE_URL` (default `http://localhost:8080`, set in
`frontend/.env`). For a physical device, set it to your machine's LAN IP.

**CORS:** the API allows the Expo Web/Metro dev origins by default. If your web app runs on
a different origin, set `APP_CORS_ORIGINS` (comma-separated) on the backend — e.g.
`APP_CORS_ORIGINS=http://localhost:8081,http://localhost:19006`.

## Exercising the write endpoints

Three ways, easiest first:

1. **In the app** — the tracker has **Generate QR** and **Pay** buttons. Each opens a small
   form, signs the request server-side, submits it, and refreshes the table. No secret or
   signature handling in the browser. This uses the demo-sign endpoint below.
2. **Swagger UI** — `http://localhost:8080/swagger-ui/index.html`. Operations, request/response
   schemas with examples, the `X-TIMESTAMP`/`X-SIGNATURE` header params, and the error codes
   (400/401/404/409) are all documented there.
3. **curl / REST client** — `docs/api.http`, signing with `tools/sign.mjs` (see below).

### Signature recipe (simulated SNAP)

Both write endpoints require `X-TIMESTAMP` and `X-SIGNATURE` headers:

```
stringToSign = METHOD + ":" + relativeUrl + ":" + lowerHex(SHA-256(minify(body))) + ":" + X-TIMESTAMP
X-SIGNATURE  = base64( HMAC-SHA256(stringToSign, clientSecret) )      # default secret: test-super-secret-key
```

A signature is **single-use** (replay-guarded) and valid for **60 seconds** (`APP_TS_TOLERANCE`).
So a request must be sent **once, within a minute** of signing, with the **exact body** that
was signed — otherwise you get `401` (`Stale or invalid X-TIMESTAMP`, `Duplicate request`, or
`Invalid Signature`). Generate a fresh request (prints a ready-to-run curl):

```bash
node tools/sign.mjs POST /api/v1/qr/generate \
  '{"partnerReferenceNo":"DIRECT-API-NMS-demo1","merchantId":"EP27842182","amount":{"value":"10000.00","currency":"IDR"}}'
```

### Demo signing endpoint (`POST /api/v1/qr/demo/sign`)

So the UI (and quick demos) never have to hand-paste signatures, the backend exposes a
**demo-only** signer: send it `{method, relativeUrl, body}` and it returns
`{timestamp, signature, canonicalBody}`; you then POST `canonicalBody` **verbatim** with the
returned headers. It is gated by `app.security.demo-sign-enabled` (default `true`;
`APP_DEMO_SIGN_ENABLED=false` to disable) and **must stay off in any real deployment** — it
will sign anything. Read endpoints (`GET /api/v1/qr/transactions...`) are always unsigned.

See [docs/API.md](docs/API.md) for the full reference and [docs/api.http](docs/api.http) for
a runnable collection.

## Tests

```bash
cd backend && ./mvnw test          # 4 signature unit + 19 Testcontainers integration = 23
```

Integration tests spin up a real PostgreSQL via Testcontainers (Docker required). If the
host daemon is newer than the bundled client, the Docker API version is pinned via
`-Ddocker.api.version=1.43` (already defaulted in `pom.xml`; override if needed).

## Verified end-to-end

`generate` → `2004700` + row persisted · `payment` → `2005100` + status `PAID`/`paidDate`
set + outbound notification received at the sink · amount 0 → `400` · bad signature → `401`
· unknown ref → `404` · in-app **Generate QR → Pay** flips the tracker row to **SUCCESS** ·
Swagger UI + OpenAPI live. See [docs/API.md](docs/API.md) for the full request/response
reference.
