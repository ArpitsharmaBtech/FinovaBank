const TONES = {
  blue: 'bg-royal-50 text-royal-600', green: 'bg-accent-50 text-accent-600',
  amber: 'bg-amber-50 text-amber-600', red: 'bg-red-50 text-red-600', slate: 'bg-slate-100 text-slate-600',
};

export default function StatCard({ label, value, icon: Icon, tone = 'blue', hint }) {
  return (
    <div className="card p-5">
      <div className="flex items-center justify-between">
        <p className="text-sm font-medium text-slate-500">{label}</p>
        {Icon && <span className={`rounded-xl p-2 ${TONES[tone]}`}><Icon className="h-5 w-5" /></span>}
      </div>
      <p className="mt-3 text-2xl font-bold tracking-tight text-navy-900">{value}</p>
      {hint && <p className="mt-1 text-xs text-slate-400">{hint}</p>}
    </div>
  );
}
