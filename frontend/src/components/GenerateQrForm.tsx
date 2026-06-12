import { LinearGradient } from 'expo-linear-gradient';
import { useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { ApiError, generateQr, GenerateQrResult } from '@/api/client';
import { FormField, FormModal } from '@/components/FormModal';
import { colors, font, gradient, radius, spacing } from '@/theme';

export function GenerateQrForm({
  visible,
  onClose,
  onSuccess,
}: {
  visible: boolean;
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [partnerReferenceNo, setPartnerRef] = useState('');
  const [merchantId, setMerchantId] = useState('');
  const [value, setValue] = useState('');
  const [currency, setCurrency] = useState('IDR');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<GenerateQrResult | null>(null);

  const reset = () => {
    setPartnerRef('');
    setMerchantId('');
    setValue('');
    setCurrency('IDR');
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
      const res = await generateQr({ partnerReferenceNo, merchantId, value, currency });
      setResult(res);
      onSuccess();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Unexpected error');
    } finally {
      setSubmitting(false);
    }
  };

  const copy = (text: string) => {
    if (typeof navigator !== 'undefined' && navigator.clipboard) {
      navigator.clipboard.writeText(text);
    }
  };

  return (
    <FormModal visible={visible} title="Generate QR" onClose={close}>
      {result ? (
        <View style={styles.resultBox}>
          <Text style={styles.resultLabel}>REFERENCE NO</Text>
          <Text style={styles.resultRef} selectable>{result.referenceNo}</Text>
          <Text style={styles.resultLabel}>QR CONTENT</Text>
          <Text style={styles.qrContent} selectable>{result.qrContent}</Text>
          <Pressable onPress={() => copy(result.qrContent)} style={styles.secondary}>
            <Text style={styles.secondaryText}>Copy QR content</Text>
          </Pressable>
          <Pressable onPress={close}>
            <LinearGradient colors={gradient} start={{ x: 0, y: 0 }} end={{ x: 1, y: 0 }} style={styles.primary}>
              <Text style={styles.primaryText}>Done</Text>
            </LinearGradient>
          </Pressable>
        </View>
      ) : (
        <>
          <FormField label="Partner Reference No" value={partnerReferenceNo} onChange={setPartnerRef} placeholder="INV-20250725-0001" />
          <FormField label="Merchant ID" value={merchantId} onChange={setMerchantId} placeholder="EP27842182" />
          <FormField label="Amount" value={value} onChange={setValue} placeholder="10000.00" />
          <FormField label="Currency" value={currency} onChange={setCurrency} placeholder="IDR" />
          {error ? <Text style={styles.error}>{error}</Text> : null}
          <Pressable onPress={submit} disabled={submitting}>
            <LinearGradient colors={gradient} start={{ x: 0, y: 0 }} end={{ x: 1, y: 0 }} style={[styles.primary, submitting && styles.disabled]}>
              {submitting ? <ActivityIndicator color="#FFFFFF" /> : <Text style={styles.primaryText}>Generate</Text>}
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
  secondary: {
    paddingHorizontal: spacing.xl,
    paddingVertical: spacing.md,
    borderRadius: radius.sm,
    alignItems: 'center',
    backgroundColor: colors.inputFill,
    marginTop: spacing.md,
  },
  secondaryText: { color: colors.textMuted, fontFamily: font.bold },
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
  qrContent: { fontSize: 12, fontFamily: font.regular, color: colors.text },
});
