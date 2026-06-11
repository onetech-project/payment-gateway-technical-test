import { useQuery, UseQueryResult } from '@tanstack/react-query';
import { useState } from 'react';
import {
  ActivityIndicator,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { searchTransactions, TransactionFilters, TransactionView } from '@/api/client';
import { TransactionCard } from '@/components/TransactionCard';
import { TransactionTable } from '@/components/TransactionTable';
import { useResponsive } from '@/hooks/useResponsive';
import { colors, radius, spacing } from '@/theme';

const STATUS_OPTIONS = ['', 'INITIATED', 'PAID', 'FAILED', 'EXPIRED'];

export default function TrackerScreen() {
  const { isWide } = useResponsive();
  const [form, setForm] = useState<TransactionFilters>({});
  const [applied, setApplied] = useState<TransactionFilters>({});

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
  return (
    <View style={styles.panel}>
      <Text style={styles.panelTitle}>Filter</Text>
      <View style={[styles.fieldGrid, isWide && styles.fieldGridWide]}>
        <Field label="Merchant ID" value={form.merchantId} onChange={(v) => setField('merchantId', v)} />
        <Field label="Trx ID" value={form.trxId} onChange={(v) => setField('trxId', v)} />
        <Field
          label="Partner Reference No"
          value={form.partnerReferenceNo}
          onChange={(v) => setField('partnerReferenceNo', v)}
        />
        <Field
          label="Reference No"
          value={form.referenceNo}
          onChange={(v) => setField('referenceNo', v)}
        />
        <Field
          label="Transaction Date (YYYY-MM-DD)"
          value={form.transactionDate}
          onChange={(v) => setField('transactionDate', v)}
          placeholder="2025-07-25"
        />
        <Field
          label="Paid Date (YYYY-MM-DD)"
          value={form.paidDate}
          onChange={(v) => setField('paidDate', v)}
          placeholder="2025-07-25"
        />
      </View>

      <Text style={styles.fieldLabel}>Status</Text>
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

      <View style={styles.actions}>
        <Pressable onPress={onSearch} style={[styles.button, styles.primary]}>
          <Text style={styles.primaryText}>Search</Text>
        </Pressable>
        <Pressable onPress={onReset} style={[styles.button, styles.secondary]}>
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
}: {
  label: string;
  value?: string;
  onChange: (v: string) => void;
  placeholder?: string;
}) {
  return (
    <View style={styles.field}>
      <Text style={styles.fieldLabel}>{label}</Text>
      <TextInput
        value={value ?? ''}
        onChangeText={onChange}
        placeholder={placeholder}
        placeholderTextColor={colors.textMuted}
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
        <ActivityIndicator size="large" color={colors.brandNavy} />
        <Text style={styles.stateText}>Loading transactions…</Text>
      </View>
    );
  }

  if (query.isError) {
    return (
      <View style={styles.stateBox}>
        <Text style={styles.errorTitle}>Something went wrong</Text>
        <Text style={styles.stateText}>{(query.error as Error)?.message ?? 'Unknown error'}</Text>
        <Pressable onPress={() => query.refetch()} style={[styles.button, styles.primary, styles.retry]}>
          <Text style={styles.primaryText}>Retry</Text>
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

  panel: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
    marginBottom: spacing.lg,
  },
  panelTitle: {
    fontSize: 16,
    fontWeight: '800',
    color: colors.brandNavy,
    marginBottom: spacing.md,
  },
  fieldGrid: { gap: spacing.md },
  fieldGridWide: { flexDirection: 'row', flexWrap: 'wrap' },
  field: { flexGrow: 1, flexBasis: 220, marginBottom: spacing.sm },
  fieldLabel: {
    fontSize: 12,
    fontWeight: '700',
    color: colors.textMuted,
    marginBottom: spacing.xs,
  },
  input: {
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: radius.sm,
    paddingHorizontal: spacing.md,
    paddingVertical: Platform.OS === 'web' ? spacing.sm : spacing.md,
    fontSize: 14,
    color: colors.text,
    backgroundColor: colors.surface,
  },
  statusRow: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm, marginTop: spacing.xs },
  chip: {
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.xs,
    borderRadius: radius.pill,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.bg,
  },
  chipActive: { backgroundColor: colors.brandNavy, borderColor: colors.brandNavy },
  chipText: { fontSize: 12, fontWeight: '700', color: colors.textMuted },
  chipTextActive: { color: '#FFFFFF' },

  actions: { flexDirection: 'row', gap: spacing.md, marginTop: spacing.lg },
  button: {
    paddingHorizontal: spacing.xl,
    paddingVertical: spacing.md,
    borderRadius: radius.sm,
    alignItems: 'center',
  },
  primary: { backgroundColor: colors.brandGreen },
  primaryText: { color: '#FFFFFF', fontWeight: '800' },
  secondary: { backgroundColor: colors.bg, borderWidth: 1, borderColor: colors.border },
  secondaryText: { color: colors.textMuted, fontWeight: '700' },
  retry: { marginTop: spacing.md },

  resultsHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: spacing.md,
  },
  resultsTitle: { fontSize: 16, fontWeight: '800', color: colors.text },
  resultsCount: { fontSize: 13, color: colors.textMuted, fontWeight: '600' },

  stateBox: {
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: spacing.xxl,
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    gap: spacing.sm,
  },
  stateText: { fontSize: 14, color: colors.textMuted, textAlign: 'center' },
  errorTitle: { fontSize: 16, fontWeight: '800', color: colors.failed },
  emptyTitle: { fontSize: 16, fontWeight: '800', color: colors.brandNavy },
});
