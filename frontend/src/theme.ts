/** Modern Fintech palette + shared design tokens. */
export const colors = {
  accent: '#4F46E5',
  accentAlt: '#9333EA',

  bg: '#FAFAFC',
  surface: '#FFFFFF',
  inputFill: '#F4F4F8',
  border: '#E5E7EB',
  text: '#111827',
  textMuted: '#6B7280',
  textFaint: '#9CA3AF',

  // Status colors
  success: '#15803D',
  successBg: '#DCFCE7',
  pending: '#B45309',
  pendingBg: '#FEF3C7',
  failed: '#B91C1C',
  failedBg: '#FEE2E2',
  expired: '#6B7280',
  expiredBg: '#F4F4F8',

  // Legacy aliases so consumers compile until they are restyled (removed in Task 10)
  brandNavy: '#4F46E5',
  brandNavyDark: '#4338CA',
  brandGreen: '#4F46E5',
  brandBlue: '#4F46E5',
} as const;

/** Accent gradient, left → right (buttons, active chips). */
export const gradient: [string, string] = [colors.accent, colors.accentAlt];

/** Inter weights loaded in app/_layout.tsx — use fontFamily, not fontWeight. */
export const font = {
  regular: 'Inter_400Regular',
  semibold: 'Inter_600SemiBold',
  bold: 'Inter_700Bold',
  extrabold: 'Inter_800ExtraBold',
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
  sm: 9,
  md: 12,
  lg: 14,
  pill: 999,
} as const;

/** Soft indigo elevation used instead of borders on cards. */
export const shadow = {
  card: {
    shadowColor: '#4F46E5',
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.1,
    shadowRadius: 16,
    elevation: 3,
  },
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
