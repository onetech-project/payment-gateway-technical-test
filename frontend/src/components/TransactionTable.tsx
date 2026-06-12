import { Link } from 'expo-router';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { TransactionView } from '@/api/client';
import { formatAmount, formatDateTime } from '@/format';
import { StatusPill } from '@/components/StatusPill';
import { colors, font, radius, shadow, spacing } from '@/theme';

/** Dense table layout for wide screens — mirrors the "Web Application" slide. */
export function TransactionTable({ rows }: { rows: TransactionView[] }) {
  return (
    <View style={styles.cardShell}>
      <ScrollView horizontal showsHorizontalScrollIndicator>
        <View style={styles.table}>
          <View style={[styles.row, styles.headerRow]}>
            <Text style={[styles.cell, styles.colNo, styles.headerText]}>No</Text>
            <Text style={[styles.cell, styles.colDate, styles.headerText]}>Trx Date</Text>
            <Text style={[styles.cell, styles.colMerchant, styles.headerText]}>Merchant / Ref No</Text>
            <Text style={[styles.cell, styles.colPartner, styles.headerText]}>Merchant Ref No</Text>
            <Text style={[styles.cell, styles.colAmount, styles.headerText, styles.amountHeader]}>
              Amount
            </Text>
            <Text style={[styles.cell, styles.colMpan, styles.headerText]}>MPAN</Text>
            <Text style={[styles.cell, styles.colStatus, styles.headerText]}>Status</Text>
            <Text style={[styles.cell, styles.colAction, styles.headerText]}>Action</Text>
          </View>

          {rows.map((tx, idx) => (
            <Link key={tx.referenceNo} href={`/${tx.referenceNo}`} asChild>
              <Pressable>
                {({ pressed }) => (
                  <View style={[styles.row, pressed && styles.rowPressed]}>
                    <Text style={[styles.cell, styles.colNo, styles.body]}>{idx + 1}</Text>
                    <Text style={[styles.cell, styles.colDate, styles.body]}>
                      {formatDateTime(tx.transactionDate)}
                    </Text>
                    <View style={[styles.cell, styles.colMerchant]}>
                      <Text style={styles.merchantName} numberOfLines={1}>
                        {tx.merchantName ?? tx.merchantId}
                      </Text>
                      <Text style={styles.merchantRef} numberOfLines={1}>{tx.referenceNo}</Text>
                    </View>
                    <Text style={[styles.cell, styles.colPartner, styles.body]} numberOfLines={1}>
                      {tx.partnerReferenceNo ?? '-'}
                    </Text>
                    <Text style={[styles.cell, styles.colAmount, styles.amount]}>
                      {formatAmount(tx.amount, tx.currency)}
                    </Text>
                    <Text style={[styles.cell, styles.colMpan, styles.body]} numberOfLines={1}>
                      {tx.mpan ?? '-'}
                    </Text>
                    <View style={[styles.cell, styles.colStatus]}>
                      <StatusPill status={tx.status} />
                    </View>
                    <Text style={[styles.cell, styles.colAction, styles.link]}>View</Text>
                  </View>
                )}
              </Pressable>
            </Link>
          ))}
        </View>
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  cardShell: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    overflow: 'hidden',
    ...shadow.card,
  },
  table: {
    minWidth: 1080,
    backgroundColor: colors.surface,
  },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
    paddingVertical: spacing.md,
    paddingHorizontal: spacing.sm,
  },
  headerRow: {
    backgroundColor: colors.bg,
    borderBottomWidth: 1,
  },
  rowPressed: {
    backgroundColor: colors.bg,
  },
  cell: {
    paddingHorizontal: spacing.sm,
    fontSize: 13,
    color: colors.text,
  },
  body: { fontFamily: font.regular },
  headerText: {
    fontFamily: font.bold,
    color: colors.textMuted,
    fontSize: 11,
    textTransform: 'uppercase',
    letterSpacing: 0.6,
  },
  amountHeader: { textAlign: 'right' },
  merchantName: { fontSize: 13, fontFamily: font.bold, color: colors.text },
  merchantRef: { fontSize: 11, fontFamily: font.regular, color: colors.textFaint, marginTop: 1 },
  amount: { fontFamily: font.bold, textAlign: 'right' },
  link: { color: colors.accent, fontFamily: font.bold },
  colNo: { width: 44 },
  colDate: { width: 150 },
  colMerchant: { width: 180 },
  colPartner: { width: 200 },
  colAmount: { width: 140 },
  colMpan: { width: 160 },
  colStatus: { width: 120 },
  colAction: { width: 76 },
});
