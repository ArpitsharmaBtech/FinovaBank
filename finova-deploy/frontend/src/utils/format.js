const inr = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 2 });

export const formatCurrency = (v) => inr.format(Number(v ?? 0));

export function formatDateTime(v) {
  if (!v) return '-';
  return new Date(v).toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

export function formatDate(v) {
  if (!v) return '-';
  const d = /^\d{4}-\d{2}-\d{2}$/.test(v) ? new Date(`${v}T00:00:00`) : new Date(v);
  return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
}

export const TYPE_LABELS = {
  DEPOSIT: 'Deposit',
  WITHDRAWAL: 'Withdrawal',
  TRANSFER_SENT: 'Transfer Sent',
  TRANSFER_RECEIVED: 'Transfer Received',
};
export const typeLabel = (t) => TYPE_LABELS[t] ?? t;
export const isCredit = (t) => t === 'DEPOSIT' || t === 'TRANSFER_RECEIVED';

export const newIdempotencyKey = () =>
  (globalThis.crypto?.randomUUID?.() ?? `${Date.now()}-${Math.random().toString(16).slice(2)}`);

export const todayIso = () => new Date().toISOString().slice(0, 10);

export const digitsOnly = (v, max) => v.replace(/\D/g, '').slice(0, max);
