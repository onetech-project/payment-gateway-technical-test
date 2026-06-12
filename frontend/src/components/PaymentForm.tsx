import { LinearGradient } from 'expo-linear-gradient';
import { useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { ApiError, PaymentResult, submitPayment } from '@/api/client';
import { FormField, FormModal } from '@/components/FormModal';
import { colors, font, gradient, radius, spacing } from '@/theme';

export function PaymentForm({
  visible,
  onClose,
  onSuccess,
}: {
  visible: boolean;
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [originalReferenceNo, setRef] = useState('');
  const [transactionStatusDesc, setStatus] = useState('success');
  const [value, setValue] = useState('');
  const [currency, setCurrency] = useState('IDR');
  const [paidTime, setPaidTime] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<PaymentResult | null>(null);

  const reset = () => {
    setRef('');
    setStatus('success');
    setValue('');
    setCurrency('IDR');
    setPaidTime('');
    setError(null);
    setResult(null);
    setSubmitting(false);
  };

  const close = () => {
    reset();
    onClose();
  };

  const submit = async () => {
    setSubmitting(true);
    setError(null);
    try {
      const res = await submitPayment({
        originalReferenceNo,
        transactionStatusDesc,
        value,
        currency,
        paidTime,
      });
      setResult(res);
      onSuccess();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Unexpected error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <FormModal visible={visible} title="Pay" onClose={close}>
      {result ? (
        <View style={styles.resultBox}>
          <Text style={styles.resultLabel}>STATUS</Text>
          <Text style={styles.resultRef}>{result.transactionStatusDesc}</Text>
          <Pressable onPress={close}>
            <LinearGradient colors={gradient} start={{ x: 0, y: 0 }} end={{ x: 1, y: 0 }} style={styles.primary}>
              <Text style={styles.primaryText}>Done</Text>
            </LinearGradient>
          </Pressable>
        </View>
      ) : (
        <>
          <FormField label="Original Reference No" value={originalReferenceNo} onChange={setRef} placeholder="A0000000001" />
          <FormField label="Transaction Status Desc" value={transactionStatusDesc} onChange={setStatus} placeholder="success" />
          <FormField label="Amount" value={value} onChange={setValue} placeholder="10000.00" />
          <FormField label="Currency" value={currency} onChange={setCurrency} placeholder="IDR" />
          <FormField label="Paid Time (optional, ISO-8601)" value={paidTime} onChange={setPaidTime} placeholder="2025-07-25T10:20:00+07:00" />
          {error ? <Text style={styles.error}>{error}</Text> : null}
          <Pressable onPress={submit} disabled={submitting}>
            <LinearGradient colors={gradient} start={{ x: 0, y: 0 }} end={{ x: 1, y: 0 }} style={[styles.primary, submitting && styles.disabled]}>
              {submitting ? <ActivityIndicator color="#FFFFFF" /> : <Text style={styles.primaryText}>Submit Payment</Text>}
            </LinearGradient>
          </Pressable>
        </>
      )}
    </FormModal>
  );
}

const styles = StyleSheet.create({
  primary: {
    paddingHorizontal: spacing.xl,
    paddingVertical: spacing.md,
    borderRadius: radius.sm,
    alignItems: 'center',
    marginTop: spacing.md,
  },
  primaryText: { color: '#FFFFFF', fontFamily: font.extrabold },
  disabled: { opacity: 0.6 },
  error: { color: colors.failed, fontFamily: font.semibold, fontSize: 13, marginTop: spacing.sm },
  resultBox: { gap: spacing.xs },
  resultLabel: {
    fontSize: 11,
    fontFamily: font.bold,
    color: colors.textMuted,
    letterSpacing: 0.6,
    marginTop: spacing.sm,
  },
  resultRef: { fontSize: 18, fontFamily: font.extrabold, color: colors.accent },
});
