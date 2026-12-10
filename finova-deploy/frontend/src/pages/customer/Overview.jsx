import { ArrowDownToLine, ArrowLeftRight, ArrowUpFromLine, Download } from 'lucide-react';
import { Link } from 'react-router-dom';
import { ErrorBox, PageLoader } from '../../components/common/Spinner';
import StatusBadge from '../../components/common/StatusBadge';
import StatCard from '../../components/dashboard/StatCard';
import EmptyState from '../../components/common/EmptyState';
import { useAuth } from '../../context/AuthContext';
import useFetch from '../../hooks/useFetch';
import { customerService } from '../../services/customerService';
import { formatCurrency, formatDateTime, isCredit, typeLabel } from '../../utils/format';

export default function Overview() {
  const { user } = useAuth();
  const { data: d, loading, error, reload } = useFetch(() => customerService.dashboard());
  if (loading) return <PageLoader />;
  if (error) return <ErrorBox message={error} onRetry={reload} />;

  return (
    <>
      <h1 className="text-2xl font-bold">Welcome back, {d.fullName.split(' ')[0]}</h1>
      <p className="mb-6 mt-1 text-sm text-slate-500">Here is a summary of your account.</p>

      {d.accountStatus === 'BLOCKED' && <div className="mb-6 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">Your account is blocked. Transfers are disabled. Please contact the bank.</div>}

      <div className="rounded-3xl bg-gradient-to-br from-navy-900 to-royal-700 p-6 text-white shadow-card sm:p-8">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="text-sm text-white/60">Available balance</p>
            <p className="mt-1 text-4xl font-extrabold tracking-tight">{formatCurrency(d.balance)}</p>
          </div>
          <StatusBadge status={d.accountStatus} />
        </div>
        <div className="mt-8 grid gap-4 text-sm sm:grid-cols-2">
          <div><p className="text-white/50">Account holder</p><p className="font-semibold">{d.fullName}</p></div>
          <div><p className="text-white/50">Account number</p><p className="font-mono font-semibold tracking-widest">{d.accountNumber}</p></div>
        </div>
      </div>

      <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Total deposits" value={formatCurrency(d.totalDeposits)} icon={ArrowDownToLine} tone="green" />
        <StatCard label="Total withdrawals" value={formatCurrency(d.totalWithdrawals)} icon={ArrowUpFromLine} tone="amber" />
        <StatCard label="Total transfers sent" value={formatCurrency(d.totalTransfers)} icon={ArrowLeftRight} tone="blue" />
        <StatCard label="Transfers received" value={formatCurrency(d.totalReceived)} icon={Download} tone="slate" />
      </div>

      <div className="card mt-6 overflow-hidden">
        <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
          <h2 className="font-semibold">Recent transactions</h2>
          <Link to="/customer/transactions" className="text-sm font-medium text-royal-600 hover:underline">View all</Link>
        </div>
        {d.recentTransactions.length === 0 ? <EmptyState title="No transactions yet" text={`Account ${user.accountNumber} has no activity.`} /> : (
          <ul className="divide-y divide-slate-100">
            {d.recentTransactions.map((t) => (
              <li key={t.id} className="flex items-center justify-between gap-4 px-5 py-3.5">
                <div className="min-w-0"><p className="text-sm font-medium text-slate-800">{typeLabel(t.type)}</p><p className="truncate text-xs text-slate-400">{formatDateTime(t.createdAt)} · {t.reference}</p></div>
                <p className={`shrink-0 text-sm font-semibold ${isCredit(t.type) ? 'text-emerald-600' : 'text-slate-800'}`}>{isCredit(t.type) ? '+' : '-'} {formatCurrency(t.amount)}</p>
              </li>
            ))}
          </ul>
        )}
      </div>
    </>
  );
}
