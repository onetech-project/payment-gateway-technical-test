/** Formatting helpers shared across the tracker UI. */

export function formatAmount(value: number, currency = 'IDR'): string {
  const formatted = new Intl.NumberFormat('id-ID', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(value ?? 0);
  return currency === 'IDR' ? `Rp ${formatted}` : `${formatted} ${currency}`;
}

export function formatDateTime(iso: string | null): string {
  if (!iso) return '-';
  const d = new Date(iso);
  if (isNaN(d.getTime())) return iso;
  // Render consistently in Jakarta time with the zone abbreviation, so a settled
  // payment reads the same regardless of the viewer's device timezone.
  return new Intl.DateTimeFormat('en-GB', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    timeZone: 'Asia/Jakarta',
    timeZoneName: 'short',
  }).format(d);
}
