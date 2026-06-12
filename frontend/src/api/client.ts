/**
 * Typed client for the Payment Gateway Test backend.
 * Read endpoints (the Merchant Status Tracker) are unsigned. The signed write endpoints are
 * exercised via signedPost(): it asks the demo-sign endpoint for a fresh signature + canonical
 * body, then POSTs that body verbatim with the signature headers (so the 60s window, replay
 * guard, and minification never trip).
 */

export const API_BASE_URL =
  process.env.EXPO_PUBLIC_API_BASE_URL?.replace(/\/$/, '') || 'http://localhost:8080';

export interface TransactionView {
  referenceNo: string;
  partnerReferenceNo: string | null;
  merchantId: string;
  merchantName: string | null;
  trxId: string | null;
  amount: number;
  currency: string;
  status: string;
  mpan: string | null;
  cpan: string | null;
  issuer: string | null;
  custRefNo: string | null;
  rrn: string | null;
  transactionDate: string | null;
  expiresAt: string | null;
  paidDate: string | null;
}

/** Paged search envelope returned by GET /api/v1/qr/transactions. */
export interface PagedTransactions {
  content: TransactionView[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** Default request timeout (ms); a hung connection rejects instead of spinning forever. */
const REQUEST_TIMEOUT_MS = 10_000;

async function fetchJson(url: string): Promise<Response> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);
  try {
    return await fetch(url, { signal: controller.signal });
  } catch (err) {
    if (err instanceof Error && err.name === 'AbortError') {
      throw new ApiError(0, 'Request timed out — check your connection');
    }
    throw new ApiError(0, 'Network error — could not reach the server');
  } finally {
    clearTimeout(timer);
  }
}

export interface TransactionFilters {
  merchantId?: string;
  trxId?: string;
  partnerReferenceNo?: string;
  referenceNo?: string;
  status?: string;
  transactionDate?: string; // yyyy-MM-dd
  paidDate?: string; // yyyy-MM-dd
}

/** Raised so the UI can distinguish 404 ("not found") from other failures. */
export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
    this.name = 'ApiError';
  }
}

function buildQuery(filters: TransactionFilters): string {
  const params = new URLSearchParams();
  Object.entries(filters).forEach(([key, value]) => {
    if (value != null && String(value).trim() !== '') {
      params.append(key, String(value).trim());
    }
  });
  const qs = params.toString();
  return qs ? `?${qs}` : '';
}

export async function searchTransactions(
  filters: TransactionFilters,
): Promise<TransactionView[]> {
  const res = await fetchJson(`${API_BASE_URL}/api/v1/qr/transactions${buildQuery(filters)}`);
  if (!res.ok) {
    throw new ApiError(res.status, `Request failed (${res.status})`);
  }
  const data = (await res.json()) as PagedTransactions;
  if (!data || !Array.isArray(data.content)) {
    throw new ApiError(500, 'Unexpected response from server');
  }
  return data.content;
}

export async function getTransaction(referenceNo: string): Promise<TransactionView> {
  const res = await fetchJson(
    `${API_BASE_URL}/api/v1/qr/transactions/${encodeURIComponent(referenceNo)}`,
  );
  if (res.status === 404) {
    throw new ApiError(404, 'Transaksi Tidak Ditemukan');
  }
  if (!res.ok) {
    throw new ApiError(res.status, `Request failed (${res.status})`);
  }
  return res.json();
}

export interface AmountInput {
  value: string;
  currency: string;
}

export interface GenerateQrForm {
  partnerReferenceNo: string;
  merchantId: string;
  value: string;
  currency: string;
}

export interface GenerateQrResult {
  responseCode: string;
  responseMessage: string;
  referenceNo: string;
  partnerReferenceNo: string;
  qrContent: string;
}

export interface PaymentForm {
  originalReferenceNo: string;
  transactionStatusDesc: string;
  value: string;
  currency: string;
  paidTime?: string;
}

export interface PaymentResult {
  responseCode: string;
  responseMessage: string;
  transactionStatusDesc: string;
}

interface DemoSignResponse {
  timestamp: string;
  signature: string;
  canonicalBody: string;
}

async function postJson(url: string, init: RequestInit): Promise<Response> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);
  try {
    return await fetch(url, { ...init, signal: controller.signal });
  } catch (err) {
    if (err instanceof Error && err.name === 'AbortError') {
      throw new ApiError(0, 'Request timed out — check your connection');
    }
    throw new ApiError(0, 'Network error — could not reach the server');
  } finally {
    clearTimeout(timer);
  }
}

/** Extracts the backend's responseMessage from a SNAP error body, or a generic fallback. */
async function snapError(res: Response): Promise<ApiError> {
  try {
    const data = await res.json();
    if (data && typeof data.responseMessage === 'string') {
      return new ApiError(res.status, data.responseMessage);
    }
  } catch {
    // non-JSON body — fall through
  }
  return new ApiError(res.status, `Request failed (${res.status})`);
}

/**
 * Signs `bodyObject` via the demo-sign endpoint, then POSTs the returned canonical body
 * verbatim to `relativeUrl` with the signature headers.
 */
export async function signedPost<T>(relativeUrl: string, bodyObject: unknown): Promise<T> {
  const signRes = await postJson(`${API_BASE_URL}/api/v1/qr/demo/sign`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ method: 'POST', relativeUrl, body: bodyObject }),
  });
  if (!signRes.ok) {
    throw await snapError(signRes);
  }
  const { timestamp, signature, canonicalBody } = (await signRes.json()) as DemoSignResponse;

  const res = await postJson(`${API_BASE_URL}${relativeUrl}`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-TIMESTAMP': timestamp,
      'X-SIGNATURE': signature,
    },
    body: canonicalBody,
  });
  if (!res.ok) {
    throw await snapError(res);
  }
  return res.json() as Promise<T>;
}

export async function generateQr(form: GenerateQrForm): Promise<GenerateQrResult> {
  return signedPost<GenerateQrResult>('/api/v1/qr/generate', {
    partnerReferenceNo: form.partnerReferenceNo,
    merchantId: form.merchantId,
    amount: { value: form.value, currency: form.currency },
  });
}

export async function submitPayment(form: PaymentForm): Promise<PaymentResult> {
  const body: Record<string, unknown> = {
    originalReferenceNo: form.originalReferenceNo,
    transactionStatusDesc: form.transactionStatusDesc,
    amount: { value: form.value, currency: form.currency },
  };
  if (form.paidTime && form.paidTime.trim() !== '') {
    body.paidTime = form.paidTime.trim();
  }
  return signedPost<PaymentResult>('/api/v1/qr/payment', body);
}
