/** Manjo brand palette + shared design tokens (derived from the slide deck). */
export const colors = {
  brandNavy: '#0B3D6B',
  brandNavyDark: '#07294A',
  brandGreen: '#3DAE2B',
  brandBlue: '#1E9BD7',

  bg: '#F4F6F9',
  surface: '#FFFFFF',
  border: '#E3E8EF',
  text: '#16202C',
  textMuted: '#5C6B7A',

  // Status colors
  success: '#1A8F3C',
  successBg: '#E6F5EC',
  pending: '#B7791F',
  pendingBg: '#FBF1DC',
  failed: '#C0392B',
  failedBg: '#FBE6E3',
  expired: '#6B7280',
  expiredBg: '#EEF1F4',
} as const;

export const spacing = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 24,
  xxl: 32,
} as const;

export const radius = {
  sm: 6,
  md: 10,
  lg: 16,
  pill: 999,
} as const;

/** Maps a backend status to its display label + color pair. */
export function statusStyle(status: string): { label: string; fg: string; bg: string } {
  switch (status?.toUpperCase()) {
    case 'PAID':
      return { label: 'SUCCESS', fg: colors.success, bg: colors.successBg };
    case 'INITIATED':
      return { label: 'PENDING', fg: colors.pending, bg: colors.pendingBg };
    case 'FAILED':
      return { label: 'FAILED', fg: colors.failed, bg: colors.failedBg };
    case 'EXPIRED':
      return { label: 'EXPIRED', fg: colors.expired, bg: colors.expiredBg };
    default:
      return { label: status ?? '-', fg: colors.textMuted, bg: colors.expiredBg };
  }
}
