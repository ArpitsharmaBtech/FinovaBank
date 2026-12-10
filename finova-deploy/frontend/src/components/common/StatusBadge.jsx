const TONES = {
  ACTIVE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  COMPLETED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  PENDING: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  BLOCKED: 'bg-red-50 text-red-700 ring-red-600/20',
  FAILED: 'bg-red-50 text-red-700 ring-red-600/20',
  REJECTED: 'bg-slate-100 text-slate-600 ring-slate-500/20',
  DEPOSIT: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  TRANSFER_RECEIVED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  WITHDRAWAL: 'bg-orange-50 text-orange-700 ring-orange-600/20',
  TRANSFER_SENT: 'bg-royal-50 text-royal-700 ring-royal-600/20',
};

export default function StatusBadge({ status, label }) {
  const text = label ?? String(status).replace(/_/g, ' ');
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold capitalize ring-1 ring-inset ${TONES[status] ?? 'bg-slate-100 text-slate-600 ring-slate-500/20'}`}>
      {text.toLowerCase()}
    </span>
  );
}
