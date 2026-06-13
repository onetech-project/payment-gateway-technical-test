# Payment Gateway Test — API Reference

Base URL: `http://localhost:8080`. Interactive docs: `/swagger-ui/index.html` (operations,
schemas with examples, header params, and error codes are annotated there).

All write endpoints require `X-TIMESTAMP` and `X-SIGNATURE` headers (see the signature
recipe in the [README](../README.md)). A signature is **single-use** and valid for **60
seconds**, so sign and send in one shot. Read endpoints are unsigned.

The two write flows can be driven without hand-signing in three ways: the **Generate QR** /
**Pay** buttons in the Expo app, Swagger UI, or the demo signing endpoint below.

---

## 1A — Generate QR · `POST /api/v1/qr/generate`

Validates the signature and `amount > 0`, persists a transaction in `INITIATED` status,
and returns a dummy QRIS payload.

**Request**
```json
{
  "partnerReferenceNo": "DIRECT-API-NMS-whhq7gvx58",
  "merchantId": "EP27842182",
  "amount": { "value": "10000.00", "currency": "IDR" }
}
```

**Response 200**
```json
{
  "responseCode": "2004700",
  "responseMessage": "Successful",
  "referenceNo": "A0000000578",
  "partnerReferenceNo": "DIRECT-API-NMS-whhq7gvx58",
  "qrContent": "00020101021226620015COM.EXAMPLE.WWW0118EP27842182...6304TEST"
}
```

**Errors** — `400` amount ≤ 0 (`4004701`) · `400` malformed JSON (`4000001`) · `401`
invalid signature (`4010000`) · `409` duplicate `partnerReferenceNo` (`4094700`, returned
even under concurrent duplicates).

---

## 1B — QR Payment callback · `POST /api/v1/qr/payment`

Looks up the transaction by `originalReferenceNo`, updates `status` + `paidDate` from the
callback, and fires the outbound Payment Notification when settled.

**Request**
```json
{
  "originalReferenceNo": "A0000000578",
  "originalPartnerReferenceNo": "DIRECT-API-NMS-whhq7gvx58",
  "transactionStatusDesc": "Success",
  "paidTime": "2025-09-21T09:25:00+07:00",
  "amount": { "value": "10000.00", "currency": "IDR" }
}
```

**Response 200**
```json
{ "responseCode": "2005100", "responseMessage": "Successful", "transactionStatusDesc": "Success" }
```

`transactionStatusDesc` maps to status: `Success`→`PAID`, `Expired`→`EXPIRED`,
`Pending`→`INITIATED`, anything else→`FAILED`.

**Idempotency & state machine** — a transaction can only be settled once (out of
`INITIATED`). A repeat callback with the **same** outcome is acknowledged as a no-op
(200, `paidDate` preserved); a callback with a **different** terminal status is rejected
with `409` so a settled payment can't be flipped (e.g. `PAID`→`FAILED`).

**Errors** — `400` amount mismatch vs. stored transaction (`4005101`) · `401` invalid
signature (`4010000`) · `404` reference not found (`4045100`) · `409` conflicting state
transition (`4095101`).

---

## Payment Notification (outbound, 3rd API)

On settlement the gateway POSTs a **signed** notification to the configured merchant URL
(`app.notification.callback-url`, default = the demo sink). Payload:

```json
{
  "originalReferenceNo": "A0000000578",
  "originalPartnerReferenceNo": "DIRECT-API-NMS-whhq7gvx58",
  "transactionStatusDesc": "PAID",
  "amount": { "value": "10000.00", "currency": "IDR" },
  "paidTime": "2025-09-21T02:25:00Z"
}
```

`POST /api/v1/qr/notify-sink` is the bundled demo receiver — it logs each notification and
returns `{ "responseCode": "2005200", "responseMessage": "Notification Received" }`.

---

## Merchant Status Tracker (read)

### `GET /api/v1/qr/transactions`
Filter by any combination of: `merchantId`, `trxId`, `partnerReferenceNo`, `referenceNo`,
`status`, `transactionDate` (yyyy-MM-dd), `paidDate` (yyyy-MM-dd). Results are **paged**
(`page` default `0`, `size` default `50`, capped at `100`) and sorted by `transactionDate`
descending.

```
GET /api/v1/qr/transactions?merchantId=EP27842182&status=PAID&transactionDate=2025-07-25&page=0&size=50
```

Response envelope:
```json
{
  "content": [ /* transactions, see shape below */ ],
  "page": 0,
  "size": 50,
  "totalElements": 1,
  "totalPages": 1
}
```

### `GET /api/v1/qr/transactions/{referenceNo}`
Single transaction, or `404 { "responseCode": "4045100", "responseMessage": "Transaction Not Found" }`.

Each transaction:
```json
{
  "referenceNo": "A0000000571",
  "partnerReferenceNo": "ALTO-TEST-NMS-09ynpoawcr",
  "merchantId": "EP27842182",
  "merchantName": "OLDI",
  "trxId": "TRX-0001",
  "amount": 100020.00,
  "currency": "IDR",
  "status": "PAID",
  "mpan": "9360085801751859910",
  "cpan": null,
  "issuer": "BANK TEST",
  "custRefNo": "CUST-001",
  "rrn": "RRN0001",
  "transactionDate": "2025-07-25T10:27:00Z",
  "expiresAt": "2025-07-25T10:57:00Z",
  "paidDate": "2025-07-25T10:28:00Z"
}
```

---

## Demo signing helper · `POST /api/v1/qr/demo/sign`

> **DEMO ONLY.** This endpoint signs whatever you give it, which defeats signature
> authentication — it exists so the UI and quick demos don't hand-paste signatures. It is
> gated by `app.security.demo-sign-enabled` (default `true`; set `APP_DEMO_SIGN_ENABLED=false`
> to remove it) and must never be enabled in a real deployment.

Send the request you intend to sign; get back a fresh timestamp + signature and the
**canonical body** to send verbatim. This eliminates client/server minification drift — the
class of mismatch that otherwise causes a valid-looking signature to fail.

**Request**
```json
{
  "method": "POST",
  "relativeUrl": "/api/v1/qr/generate",
  "body": {
    "partnerReferenceNo": "DIRECT-API-NMS-demo1",
    "merchantId": "EP27842182",
    "amount": { "value": "10000.00", "currency": "IDR" }
  }
}
```

**Response 200**
```json
{
  "timestamp": "2026-06-13T09:25:00.123Z",
  "signature": "base64-hmac…",
  "canonicalBody": "{\"partnerReferenceNo\":\"DIRECT-API-NMS-demo1\",\"merchantId\":\"EP27842182\",\"amount\":{\"value\":\"10000.00\",\"currency\":\"IDR\"}}"
}
```

Then POST `canonicalBody` **verbatim** to `relativeUrl` with
`X-TIMESTAMP: <timestamp>` and `X-SIGNATURE: <signature>` (within 60s, once). This is exactly
what the app's **Generate QR** / **Pay** forms do under the hood.
