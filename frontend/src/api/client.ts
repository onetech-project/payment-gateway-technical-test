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
  paidDate: string | null;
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
  const res = await fetch(`${API_BASE_URL}/api/v1/qr/transactions${buildQuery(filters)}`);
  if (!res.ok) {
    throw new ApiError(res.status, `Request failed (${res.status})`);
  }
  return res.json();
}

export async function getTransaction(referenceNo: string): Promise<TransactionView> {
  const res = await fetch(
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
