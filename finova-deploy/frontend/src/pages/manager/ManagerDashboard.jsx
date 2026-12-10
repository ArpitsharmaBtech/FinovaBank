import { ArrowDownToLine, ArrowLeftRight, ArrowUpFromLine, Ban, Clock, Receipt, UserCheck, Users } from 'lucide-react';
import { Link } from 'react-router-dom';
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { ErrorBox, PageLoader } from '../../components/common/Spinner';
import StatCard from '../../components/dashboard/StatCard';
import useFetch from '../../hooks/useFetch';
import { managerService } from '../../services/managerService';
import { formatCurrency } from '../../utils/format';

export default function ManagerDashboard() {
  const stats = useFetch(() => managerService.dashboard());
  const analytics = useFetch(() => managerService.analytics());
  if (stats.loading) return <PageLoader />;
  if (stats.error) return <ErrorBox message={stats.error} onRetry={stats.reload} />;
  const d = stats.data;
  const daily = (analytics.data?.daily ?? []).map((x) => ({ ...x, label: x.date.slice(5) }));

  return (
    <>
      <h1 className="text-2xl font-bold">Manager Dashboard</h1>
      <p className="mb-6 mt-1 text-sm text-slate-500">Live statistics from the bank's database.</p>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Total customers" value={d.totalCustomers} icon={Users} />
        <StatCard label="Active accounts" value={d.activeAccounts} icon={UserCheck} tone="green" />
        <Link to="/manager/customers?status=PENDING"><StatCard label="Pending applications" value={d.pendingApplications} icon={Clock} tone="amber" hint="Click to review" /></Link>
        <StatCard label="Blocked accounts" value={d.blockedAccounts} icon={Ban} tone="red" />
        <StatCard label="Total bank deposits" value={formatCurrency(d.totalDeposits)} icon={ArrowDownToLine} tone="green" />
        <StatCard label="Total withdrawals" value={formatCurrency(d.totalWithdrawals)} icon={ArrowUpFromLine} tone="amber" />
        <StatCard label="Total transfers" value={formatCurrency(d.totalTransfers)} icon={ArrowLeftRight} />
        <StatCard label="Total transactions" value={d.totalTransactions} icon={Receipt} tone="slate" />
      </div>
      <div className="card mt-6 p-5">
        <h2 className="mb-4 font-semibold">Last 14 days</h2>
        {analytics.loading ? <PageLoader /> : analytics.error ? <ErrorBox message={analytics.error} onRetry={analytics.reload} /> : (
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={daily}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 12 }} /><YAxis tick={{ fontSize: 12 }} width={70} />
                <Tooltip formatter={(v) => formatCurrency(v)} /><Legend />
                <Bar dataKey="deposits" name="Deposits" fill="#14b8a6" radius={[4, 4, 0, 0]} />
                <Bar dataKey="withdrawals" name="Withdrawals" fill="#f59e0b" radius={[4, 4, 0, 0]} />
                <Bar dataKey="transfers" name="Transfers" fill="#2a5bd7" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </div>
    </>
  );
}
