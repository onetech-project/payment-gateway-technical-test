/**
 * Typed client for the Manjo Payment Gateway backend.
 * Read endpoints (the Merchant Status Tracker) are unsigned; the write endpoints
 * require a SNAP signature and are exercised from the backend/Postman, not the UI.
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
