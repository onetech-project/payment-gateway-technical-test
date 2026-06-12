import { Link } from 'expo-router';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { TransactionView } from '@/api/client';
import { formatAmount, formatDateTime } from '@/format';
import { StatusPill } from '@/components/StatusPill';
import { colors, font, radius, shadow, spacing, statusStyle } from '@/theme';

/** Stacked card for narrow screens — mirrors the "Mobile Application" slide list. */
export function TransactionCard({ tx }: { tx: TransactionView }) {
  const merchant = tx.merchantName ?? tx.merchantId;
  const { fg, bg } = statusStyle(tx.status);
  return (
    <Link href={`/${tx.referenceNo}`} asChild>
      <Pressable>
        {({ pressed }) => (
          <View style={[styles.card, pressed && styles.pressed]}>
            <View style={[styles.tile, { backgroundColor: bg }]}>
              <Text style={[styles.tileText, { color: fg }]}>
                {(merchant ?? '?').slice(0, 1).toUpperCase()}
              </Text>
            </View>
            <View style={styles.left}>
              <Text style={styles.merchant} numberOfLines={1}>{merchant ?? '-'}</Text>
              <Text style={styles.sub} numberOfLines={1}>{tx.referenceNo}</Text>
              <Text style={styles.amount}>{formatAmount(tx.amount, tx.currency)}</Text>
            </View>
            <View style={styles.right}>
              <StatusPill status={tx.status} />
              <Text style={styles.date}>{formatDateTime(tx.transactionDate)}</Text>
            </View>
          </View>
        )}
      </Pressable>
    </Link>
  );
}

const styles = StyleSheet.create({
  card: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    padding: spacing.lg,
    marginBottom: spacing.md,
    ...shadow.card,
  },
  pressed: { backgroundColor: colors.bg },
  tile: {
    width: 40,
    height: 40,
    borderRadius: radius.sm,
    alignItems: 'center',
    justifyContent: 'center',
  },
  tileText: { fontSize: 16, fontFamily: font.extrabold },
  left: { flex: 1, paddingRight: spacing.md },
  right: { alignItems: 'flex-end', gap: spacing.xs },
  merchant: { fontSize: 14, fontFamily: font.bold, color: colors.text },
  sub: { fontSize: 12, fontFamily: font.regular, color: colors.textFaint, marginTop: 2 },
  amount: { fontSize: 15, fontFamily: font.extrabold, color: colors.text, marginTop: 4 },
  date: { fontSize: 12, fontFamily: font.regular, color: colors.textMuted },
});
