import { useQuery, useQueryClient, UseQueryResult } from '@tanstack/react-query';
import { LinearGradient } from 'expo-linear-gradient';
import { useState } from 'react';
import {
  ActivityIndicator,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  StyleProp,
  Text,
  TextInput,
  View,
  ViewStyle,
} from 'react-native';
import { searchTransactions, TransactionFilters, TransactionView } from '@/api/client';
import { TransactionCard } from '@/components/TransactionCard';
import { TransactionTable } from '@/components/TransactionTable';
import { GenerateQrForm } from '@/components/GenerateQrForm';
import { PaymentForm } from '@/components/PaymentForm';
import { useResponsive } from '@/hooks/useResponsive';
import { colors, font, gradient, radius, shadow, spacing } from '@/theme';

const STATUS_OPTIONS = ['', 'INITIATED', 'PAID', 'FAILED', 'EXPIRED'];

export default function TrackerScreen() {
  const { isWide } = useResponsive();
  const [form, setForm] = useState<TransactionFilters>({});
  const [applied, setApplied] = useState<TransactionFilters>({});
  const queryClient = useQueryClient();
  const [showGenerate, setShowGenerate] = useState(false);
  const [showPay, setShowPay] = useState(false);

  const onWriteSuccess = () => {
    queryClient.invalidateQueries({ queryKey: ['transactions'] });
  };

  const query = useQuery({
    queryKey: ['transactions', applied],
    queryFn: () => searchTransactions(applied),
  });

  const setField = (key: keyof TransactionFilters, value: string) =>
    setForm((prev) => ({ ...prev, [key]: value }));

  const onSearch = () => setApplied(form);
  const onReset = () => {
    setForm({});
    setApplied({});
  };

  return (
    <ScrollView contentContainerStyle={styles.container}>
      <View style={[styles.content, isWide && styles.contentWide]}>
        <View style={styles.actionRow}>
          <Pressable onPress={() => setShowGenerate(true)}>
            <LinearGradient colors={gradient} start={{ x: 0, y: 0 }} end={{ x: 1, y: 0 }} style={styles.actionPrimary}>
              <Text style={styles.actionPrimaryText}>Generate QR</Text>
            </LinearGradient>
          </Pressable>
          <Pressable onPress={() => setShowPay(true)} style={styles.actionSecondary}>
            <Text style={styles.actionSecondaryText}>Pay</Text>
          </Pressable>
        </View>

        <GenerateQrForm visible={showGenerate} onClose={() => setShowGenerate(false)} onSuccess={onWriteSuccess} />
        <PaymentForm visible={showPay} onClose={() => setShowPay(false)} onSuccess={onWriteSuccess} />

        <FilterPanel
          form={form}
          setField={setField}
          onSearch={onSearch}
          onReset={onReset}
          isWide={isWide}
        />

        <View style={styles.resultsHeader}>
          <Text style={styles.resultsTitle}>Transactions</Text>
          {query.data ? <Text style={styles.resultsCount}>{query.data.length} found</Text> : null}
        </View>

        <Results query={query} isWide={isWide} />
      </View>
    </ScrollView>
  );
}

function FilterPanel({
  form,
  setField,
  onSearch,
  onReset,
  isWide,
}: {
  form: TransactionFilters;
  setField: (k: keyof TransactionFilters, v: string) => void;
  onSearch: () => void;
  onReset: () => void;
  isWide: boolean;
}) {
  const [expanded, setExpanded] = useState(false);

  return (
    <View style={styles.panel}>
      <View style={[styles.topRow, isWide && styles.topRowWide]}>
        <View style={isWide ? styles.refField : undefined}>
          <Field
            label="Reference No"
            value={form.referenceNo}
            onChange={(v) => setField('referenceNo', v)}
            placeholder="QR2025072500001"
          />
        </View>
        <Pressable onPress={() => setExpanded((e) => !e)} style={styles.moreToggle}>
          <Text style={styles.moreToggleText}>
            {expanded ? 'Less filters ▴' : 'More filters ▾'}
          </Text>
        </Pressable>
      </View>

      <View style={styles.statusRow}>
        {STATUS_OPTIONS.map((s) => {
          const active = (form.status ?? '') === s;
          return (
            <Pressable
              key={s || 'ALL'}
              onPress={() => setField('status', s)}
              style={[styles.chip, active && styles.chipActive]}
            >
              <Text style={[styles.chipText, active && styles.chipTextActive]}>{s || 'ALL'}</Text>
            </Pressable>
          );
        })}
      </View>

      {expanded ? (
        <View style={[styles.fieldGrid, isWide && styles.fieldGridWide]}>
          <Field label="Merchant ID" value={form.merchantId} onChange={(v) => setField('merchantId', v)} style={isWide ? styles.gridItem : undefined} />
          <Field label="Trx ID" value={form.trxId} onChange={(v) => setField('trxId', v)} style={isWide ? styles.gridItem : undefined} />
          <Field
            label="Partner Reference No"
            value={form.partnerReferenceNo}
            onChange={(v) => setField('partnerReferenceNo', v)}
            style={isWide ? styles.gridItem : undefined}
          />
          <Field
            label="Transaction Date (YYYY-MM-DD)"
            value={form.transactionDate}
            onChange={(v) => setField('transactionDate', v)}
            placeholder="2025-07-25"
            style={isWide ? styles.gridItem : undefined}
          />
          <Field
            label="Paid Date (YYYY-MM-DD)"
            value={form.paidDate}
            onChange={(v) => setField('paidDate', v)}
            placeholder="2025-07-25"
            style={isWide ? styles.gridItem : undefined}
          />
        </View>
      ) : null}

      <View style={styles.actions}>
        <Pressable onPress={onSearch}>
          <LinearGradient
            colors={gradient}
            start={{ x: 0, y: 0 }}
            end={{ x: 1, y: 0 }}
            style={styles.primary}
          >
            <Text style={styles.primaryText}>Search</Text>
          </LinearGradient>
        </Pressable>
        <Pressable onPress={onReset} style={styles.secondary}>
          <Text style={styles.secondaryText}>Reset</Text>
        </Pressable>
      </View>
    </View>
  );
}

function Field({
  label,
  value,
  onChange,
  placeholder,
  style,
}: {
  label: string;
  value?: string;
  onChange: (v: string) => void;
  placeholder?: string;
  style?: StyleProp<ViewStyle>;
}) {
  return (
    <View style={[styles.field, style]}>
      <Text style={styles.fieldLabel}>{label.toUpperCase()}</Text>
      <TextInput
        value={value ?? ''}
        onChangeText={onChange}
        placeholder={placeholder}
        placeholderTextColor={colors.textFaint}
        autoCapitalize="none"
        style={styles.input}
      />
    </View>
  );
}

function Results({
  query,
  isWide,
}: {
  query: UseQueryResult<TransactionView[], Error>;
  isWide: boolean;
}) {
  if (query.isLoading) {
    return (
      <View style={styles.stateBox}>
        <ActivityIndicator size="large" color={colors.accent} />
        <Text style={styles.stateText}>Loading transactions…</Text>
      </View>
    );
  }

  if (query.isError) {
    return (
      <View style={styles.stateBox}>
        <Text style={styles.errorTitle}>Something went wrong</Text>
        <Text style={styles.stateText}>{(query.error as Error)?.message ?? 'Unknown error'}</Text>
        <Pressable onPress={() => query.refetch()}>
          <LinearGradient
            colors={gradient}
            start={{ x: 0, y: 0 }}
            end={{ x: 1, y: 0 }}
            style={[styles.primary, styles.retry]}
          >
            <Text style={styles.primaryText}>Retry</Text>
          </LinearGradient>
        </Pressable>
      </View>
    );
  }

  const rows = query.data ?? [];
  if (rows.length === 0) {
    return (
      <View style={styles.stateBox}>
        <Text style={styles.emptyTitle}>Transaksi Tidak Ditemukan</Text>
        <Text style={styles.stateText}>No transactions match your filter.</Text>
      </View>
    );
  }

  if (isWide) {
    return <TransactionTable rows={rows} />;
  }
  return (
    <View>
      {rows.map((tx) => (
        <TransactionCard key={tx.referenceNo} tx={tx} />
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { padding: spacing.lg, alignItems: 'center' },
  content: { width: '100%', maxWidth: 480 },
  contentWide: { maxWidth: 1180 },
  actionRow: { flexDirection: 'row', gap: spacing.md, marginBottom: spacing.lg },
  actionPrimary: {
    paddingHorizontal: spacing.xl,
    paddingVertical: spacing.md,
    borderRadius: radius.sm,
    alignItems: 'center',
  },
  actionPrimaryText: { color: '#FFFFFF', fontFamily: font.extrabold },
  actionSecondary: {
    paddingHorizontal: spacing.xl,
    paddingVertical: spacing.md,
    borderRadius: radius.sm,
    alignItems: 'center',
    backgroundColor: colors.inputFill,
  },
  actionSecondaryText: { color: colors.textMuted, fontFamily: font.bold },

  panel: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    padding: spacing.lg,
    marginBottom: spacing.lg,
    ...shadow.card,
  },
  topRow: { gap: spacing.md, marginBottom: spacing.md },
  topRowWide: { flexDirection: 'row', alignItems: 'flex-end' },
  refField: { flexGrow: 1, flexBasis: 260 },
  moreToggle: { paddingVertical: spacing.sm, paddingHorizontal: spacing.xs },
  moreToggleText: { fontSize: 13, fontFamily: font.bold, color: colors.accent },

  fieldGrid: {
    gap: spacing.md,
    marginTop: spacing.md,
    paddingTop: spacing.md,
    borderTopWidth: 1,
    borderTopColor: colors.border,
  },
  fieldGridWide: { flexDirection: 'row', flexWrap: 'wrap' },
  field: { marginBottom: spacing.sm },
  gridItem: { flexGrow: 1, flexBasis: 220 },
  fieldLabel: {
    fontSize: 11,
    fontFamily: font.bold,
    color: colors.textMuted,
    letterSpacing: 0.6,
    marginBottom: spacing.xs,
  },
  input: {
    borderRadius: radius.sm,
    paddingHorizontal: spacing.md,
    paddingVertical: Platform.OS === 'web' ? spacing.sm : spacing.md,
    fontSize: 14,
    fontFamily: font.regular,
    color: colors.text,
    backgroundColor: colors.inputFill,
  },
  statusRow: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm },
  chip: {
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: radius.pill,
    backgroundColor: colors.inputFill,
  },
  chipActive: { backgroundColor: colors.accent },
  chipText: { fontSize: 12, fontFamily: font.bold, color: colors.textMuted },
  chipTextActive: { color: '#FFFFFF' },

  actions: { flexDirection: 'row', alignItems: 'center', gap: spacing.md, marginTop: spacing.lg },
  primary: {
    paddingHorizontal: spacing.xl,
    paddingVertical: spacing.md,
    borderRadius: radius.sm,
    alignItems: 'center',
  },
  primaryText: { color: '#FFFFFF', fontFamily: font.extrabold },
  secondary: {
    paddingHorizontal: spacing.xl,
    paddingVertical: spacing.md,
    borderRadius: radius.sm,
    alignItems: 'center',
    backgroundColor: colors.inputFill,
  },
  secondaryText: { color: colors.textMuted, fontFamily: font.bold },
  retry: { marginTop: spacing.md },

  resultsHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: spacing.md,
  },
  resultsTitle: { fontSize: 16, fontFamily: font.extrabold, color: colors.text },
  resultsCount: { fontSize: 13, color: colors.textMuted, fontFamily: font.semibold },

  stateBox: {
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: spacing.xxl,
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    gap: spacing.sm,
    ...shadow.card,
  },
  stateText: { fontSize: 14, color: colors.textMuted, textAlign: 'center', fontFamily: font.regular },
  errorTitle: { fontSize: 16, fontFamily: font.extrabold, color: colors.failed },
  emptyTitle: { fontSize: 16, fontFamily: font.extrabold, color: colors.accent },
});
