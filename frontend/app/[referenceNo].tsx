import { useQuery } from '@tanstack/react-query';
import { useLocalSearchParams } from 'expo-router';
import { ActivityIndicator, ScrollView, StyleSheet, Text, View } from 'react-native';
import { ApiError, getTransaction } from '@/api/client';
import { StatusPill } from '@/components/StatusPill';
import { formatAmount, formatDateTime } from '@/format';
import { colors, font, radius, shadow, spacing } from '@/theme';

export default function TransactionDetailScreen() {
  const { referenceNo } = useLocalSearchParams<{ referenceNo: string }>();

  const query = useQuery({
    queryKey: ['transaction', referenceNo],
    queryFn: () => getTransaction(referenceNo),
    enabled: !!referenceNo,
  });

  if (query.isLoading) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={colors.accent} />
        <Text style={styles.muted}>Loading…</Text>
      </View>
    );
  }

  if (query.isError) {
    const is404 = query.error instanceof ApiError && query.error.status === 404;
    return (
      <View style={styles.center}>
        <Text style={styles.errorTitle}>
          {is404 ? 'Transaksi Tidak Ditemukan' : 'Something went wrong'}
        </Text>
        <Text style={styles.muted}>
          {is404 ? `No transaction with reference ${referenceNo}.` : (query.error as Error).message}
        </Text>
      </View>
    );
  }

  const tx = query.data!;
  return (
    <ScrollView contentContainerStyle={styles.container}>
      <View style={styles.card}>
        <View style={styles.headerRow}>
          <View>
            <Text style={styles.label}>Reference No</Text>
            <Text style={styles.refNo}>{tx.referenceNo}</Text>
          </View>
          <StatusPill status={tx.status} />
        </View>

        <Text style={styles.amount}>{formatAmount(tx.amount, tx.currency)}</Text>

        <View style={styles.divider} />

        <Row label="Partner Reference No" value={tx.partnerReferenceNo} />
        <Row label="Merchant ID" value={tx.merchantId} />
        <Row label="Merchant Name" value={tx.merchantName} />
        <Row label="Trx ID" value={tx.trxId} />
        <Row label="MPAN" value={tx.mpan} />
        <Row label="CPAN" value={tx.cpan} />
        <Row label="Issuer" value={tx.issuer} />
        <Row label="Customer Ref No" value={tx.custRefNo} />
        <Row label="RRN" value={tx.rrn} />
        <Row label="Transaction Date" value={formatDateTime(tx.transactionDate)} />
        <Row label="Paid Date" value={formatDateTime(tx.paidDate)} />
      </View>
    </ScrollView>
  );
}

function Row({ label, value }: { label: string; value: string | null }) {
  return (
    <View style={styles.row}>
      <Text style={styles.rowLabel}>{label}</Text>
      <Text style={styles.rowValue}>{value ?? '-'}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { padding: spacing.lg, alignItems: 'center' },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: spacing.xl, gap: spacing.sm },
  muted: { color: colors.textMuted, fontSize: 14, textAlign: 'center', fontFamily: font.regular },
  errorTitle: { fontSize: 18, fontFamily: font.extrabold, color: colors.failed },

  card: {
    width: '100%',
    maxWidth: 560,
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    padding: spacing.xl,
    ...shadow.card,
  },
  headerRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'flex-start' },
  label: {
    fontSize: 11,
    fontFamily: font.bold,
    color: colors.textMuted,
    textTransform: 'uppercase',
    letterSpacing: 0.6,
  },
  refNo: { fontSize: 20, fontFamily: font.extrabold, color: colors.text, marginTop: 2 },
  amount: { fontSize: 28, fontFamily: font.extrabold, color: colors.accent, marginTop: spacing.lg },
  divider: { height: 1, backgroundColor: colors.border, marginVertical: spacing.lg },

  row: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingVertical: spacing.sm,
    gap: spacing.lg,
  },
  rowLabel: { fontSize: 13, color: colors.textMuted, flexShrink: 0, fontFamily: font.regular },
  rowValue: {
    fontSize: 13,
    color: colors.text,
    fontFamily: font.semibold,
    flexShrink: 1,
    textAlign: 'right',
  },
});
