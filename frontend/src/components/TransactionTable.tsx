import { Link } from 'expo-router';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { TransactionView } from '@/api/client';
import { formatAmount, formatDateTime } from '@/format';
import { StatusPill } from '@/components/StatusPill';
import { colors, spacing } from '@/theme';

/** Dense table layout for wide screens — mirrors the "Web Application" slide. */
export function TransactionTable({ rows }: { rows: TransactionView[] }) {
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator>
      <View style={styles.table}>
        <View style={[styles.row, styles.headerRow]}>
          <Text style={[styles.cell, styles.colNo, styles.headerText]}>No</Text>
          <Text style={[styles.cell, styles.colDate, styles.headerText]}>Trx Date</Text>
          <Text style={[styles.cell, styles.colRef, styles.headerText]}>Ref No</Text>
          <Text style={[styles.cell, styles.colMerchant, styles.headerText]}>Merchant</Text>
          <Text style={[styles.cell, styles.colPartner, styles.headerText]}>Merchant Ref No</Text>
          <Text style={[styles.cell, styles.colAmount, styles.headerText]}>Amount</Text>
          <Text style={[styles.cell, styles.colMpan, styles.headerText]}>MPAN</Text>
          <Text style={[styles.cell, styles.colStatus, styles.headerText]}>Status</Text>
          <Text style={[styles.cell, styles.colAction, styles.headerText]}>Action</Text>
        </View>

        {rows.map((tx, idx) => (
          <Link key={tx.referenceNo} href={`/${tx.referenceNo}`} asChild>
            <Pressable style={({ pressed }) => [styles.row, pressed && styles.rowPressed]}>
              <Text style={[styles.cell, styles.colNo]}>{idx + 1}</Text>
              <Text style={[styles.cell, styles.colDate]}>{formatDateTime(tx.transactionDate)}</Text>
              <Text style={[styles.cell, styles.colRef]}>{tx.referenceNo}</Text>
              <Text style={[styles.cell, styles.colMerchant]}>{tx.merchantName ?? tx.merchantId}</Text>
              <Text style={[styles.cell, styles.colPartner]} numberOfLines={1}>
                {tx.partnerReferenceNo ?? '-'}
              </Text>
              <Text style={[styles.cell, styles.colAmount]}>{formatAmount(tx.amount, tx.currency)}</Text>
              <Text style={[styles.cell, styles.colMpan]} numberOfLines={1}>{tx.mpan ?? '-'}</Text>
              <View style={[styles.cell, styles.colStatus]}>
                <StatusPill status={tx.status} />
              </View>
              <Text style={[styles.cell, styles.colAction, styles.link]}>View</Text>
            </Pressable>
          </Link>
        ))}
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  table: {
    minWidth: 1080,
    backgroundColor: colors.surface,
  },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
    paddingVertical: spacing.md,
    paddingHorizontal: spacing.sm,
  },
  headerRow: {
    backgroundColor: colors.bg,
    borderBottomWidth: 2,
  },
  rowPressed: {
    backgroundColor: colors.bg,
  },
  cell: {
    paddingHorizontal: spacing.sm,
    fontSize: 13,
    color: colors.text,
  },
  headerText: {
    fontWeight: '700',
    color: colors.textMuted,
    fontSize: 12,
    textTransform: 'uppercase',
    letterSpacing: 0.4,
  },
  link: { color: colors.brandBlue, fontWeight: '700' },
  colNo: { width: 44 },
  colDate: { width: 150 },
  colRef: { width: 130 },
  colMerchant: { width: 120 },
  colPartner: { width: 200 },
  colAmount: { width: 140 },
  colMpan: { width: 160 },
  colStatus: { width: 110 },
  colAction: { width: 76 },
});
