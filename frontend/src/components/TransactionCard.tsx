import { Link } from 'expo-router';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { TransactionView } from '@/api/client';
import { formatAmount, formatDateTime } from '@/format';
import { StatusPill } from '@/components/StatusPill';
import { colors, radius, spacing } from '@/theme';

/** Stacked card for narrow screens — mirrors the "Mobile Application" slide list. */
export function TransactionCard({ tx }: { tx: TransactionView }) {
  return (
    <Link href={`/${tx.referenceNo}`} asChild>
      <Pressable style={({ pressed }) => [styles.card, pressed && styles.pressed]}>
        <View style={styles.left}>
          <Text style={styles.ref} numberOfLines={1}>
            {tx.partnerReferenceNo ?? tx.referenceNo}
          </Text>
          <Text style={styles.amount}>{formatAmount(tx.amount, tx.currency)}</Text>
          <Text style={styles.sub}>{tx.referenceNo}</Text>
        </View>
        <View style={styles.right}>
          <StatusPill status={tx.status} />
          <Text style={styles.date}>{formatDateTime(tx.transactionDate)}</Text>
        </View>
      </Pressable>
    </Link>
  );
}

const styles = StyleSheet.create({
  card: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    backgroundColor: colors.surface,
    borderRadius: radius.md,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
    marginBottom: spacing.md,
  },
  pressed: { backgroundColor: colors.bg },
  left: { flex: 1, paddingRight: spacing.md },
  right: { alignItems: 'flex-end', gap: spacing.xs },
  ref: { fontSize: 14, fontWeight: '700', color: colors.text },
  amount: { fontSize: 15, fontWeight: '800', color: colors.brandNavy, marginTop: 2 },
  sub: { fontSize: 12, color: colors.textMuted, marginTop: 2 },
  date: { fontSize: 12, color: colors.textMuted },
});
