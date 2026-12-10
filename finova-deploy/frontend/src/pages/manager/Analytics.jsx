import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip, Legend, Bar, BarChart, CartesianGrid, XAxis, YAxis } from 'recharts';
import PageHeader from '../../components/common/PageHeader';
import { ErrorBox, PageLoader } from '../../components/common/Spinner';
import useFetch from '../../hooks/useFetch';
import { managerService } from '../../services/managerService';
import { formatCurrency, typeLabel } from '../../utils/format';

const COLORS = ['#14b8a6', '#f59e0b', '#2a5bd7', '#64748b'];

export default function Analytics() {
  const { data, loading, error, reload } = useFetch(() => managerService.analytics());
  if (loading) return <PageLoader />;
  if (error) return <ErrorBox message={error} onRetry={reload} />;
  const byType = data.byType.map((t) => ({ ...t, name: t.type === 'TRANSFER_SENT' ? 'Transfers' : typeLabel(t.type), total: Number(t.total) }));
  const byStatus = Object.entries(data.accountsByStatus).map(([name, value]) => ({ name, value }));

  return (
    <>
      <PageHeader title="Banking Analytics" subtitle="Volumes and account distribution" />
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card p-5">
          <h2 className="mb-4 font-semibold">Transaction value by type</h2>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie data={byType} dataKey="total" nameKey="name" innerRadius={55} outerRadius={95} paddingAngle={3}>{byType.map((_, i) => <Cell key={i} fill={COLORS[i % COLORS.length]} />)}</Pie>
                <Tooltip formatter={(v) => formatCurrency(v)} /><Legend />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>
        <div className="card p-5">
          <h2 className="mb-4 font-semibold">Accounts by status</h2>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={byStatus}><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="name" tick={{ fontSize: 12 }} /><YAxis allowDecimals={false} tick={{ fontSize: 12 }} /><Tooltip /><Bar dataKey="value" name="Accounts" fill="#2a5bd7" radius={[4, 4, 0, 0]} /></BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>
      <div className="card mt-6 overflow-x-auto">
        <table className="w-full min-w-[480px]">
          <thead className="bg-slate-50"><tr><th className="th">Type</th><th className="th">Transactions</th><th className="th">Total value</th></tr></thead>
          <tbody className="divide-y divide-slate-100">{byType.map((t) => <tr key={t.type}><td className="td font-medium">{t.name}</td><td className="td">{t.count}</td><td className="td">{formatCurrency(t.total)}</td></tr>)}</tbody>
        </table>
      </div>
    </>
  );
}
