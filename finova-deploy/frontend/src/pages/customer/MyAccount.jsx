import PageHeader from '../../components/common/PageHeader';
import { ErrorBox, PageLoader } from '../../components/common/Spinner';
import StatusBadge from '../../components/common/StatusBadge';
import useFetch from '../../hooks/useFetch';
import { customerService } from '../../services/customerService';
import { formatCurrency, formatDateTime } from '../../utils/format';

export default function MyAccount() {
  const { data: a, loading, error, reload } = useFetch(() => customerService.account());
  if (loading) return <PageLoader />;
  if (error) return <ErrorBox message={error} onRetry={reload} />;
  const rows = [['Account number', <span key="n" className="font-mono">{a.accountNumber}</span>], ['Account holder name', a.holderName], ['Account type', a.accountType], ['Account creation date', formatDateTime(a.createdAt)], ['Account status', <StatusBadge key="s" status={a.status} />], ['Available balance', <b key="b">{formatCurrency(a.balance)}</b>]];
  return (
    <>
      <PageHeader title="My Account" subtitle="Your account details" />
      <div className="card max-w-2xl divide-y divide-slate-100">
        {rows.map(([k, v]) => <div key={k} className="grid gap-1 px-6 py-4 sm:grid-cols-3"><span className="text-sm text-slate-500">{k}</span><span className="text-sm font-medium text-slate-800 sm:col-span-2">{v}</span></div>)}
      </div>
    </>
  );
}
