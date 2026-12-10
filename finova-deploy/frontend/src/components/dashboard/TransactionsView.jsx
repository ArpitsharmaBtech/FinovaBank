import { Receipt, Search } from 'lucide-react';
import { useState } from 'react';
import useDebounce from '../../hooks/useDebounce';
import useFetch from '../../hooks/useFetch';
import { customerService } from '../../services/customerService';
import { managerService } from '../../services/managerService';
import { formatCurrency, formatDateTime, isCredit, typeLabel } from '../../utils/format';
import EmptyState from '../common/EmptyState';
import Modal from '../common/Modal';
import PageHeader from '../common/PageHeader';
import Pagination from '../common/Pagination';
import { ErrorBox, PageLoader } from '../common/Spinner';
import StatusBadge from '../common/StatusBadge';

const CUSTOMER_TYPES = ['DEPOSIT', 'WITHDRAWAL', 'TRANSFER_SENT', 'TRANSFER_RECEIVED'];
const MANAGER_TYPES = ['DEPOSIT', 'WITHDRAWAL', 'TRANSFER_SENT'];

export function TransactionDetail({ id, scope, onClose }) {
  const svc = scope === 'manager' ? managerService : customerService;
  const { data, loading, error } = useFetch(() => svc.transaction(id), [id]);
  const rows = data && [
    ['Reference ID', data.reference], ['Date & time', formatDateTime(data.createdAt)], ['Type', typeLabel(data.type)],
    ['Status', <StatusBadge key="s" status={data.status} />], ['Amount', formatCurrency(data.amount)],
    ['Sender account', data.senderAccount ? `${data.senderAccount} (${data.senderName})` : '-'],
    ['Receiver account', data.receiverAccount ? `${data.receiverAccount} (${data.receiverName})` : '-'],
    ['Description', data.description || '-'],
  ];
  return (
    <Modal open onClose={onClose} title="Transaction details" wide>
      {loading ? <PageLoader /> : error ? <ErrorBox message={error} /> : (
        <dl className="divide-y divide-slate-100">
          {rows.map(([k, v]) => (
            <div key={k} className="grid gap-1 py-3 sm:grid-cols-3"><dt className="text-sm text-slate-500">{k}</dt><dd className="break-all text-sm font-medium text-slate-800 sm:col-span-2">{v}</dd></div>
          ))}
        </dl>
      )}
    </Modal>
  );
}

export default function TransactionsView({ scope }) {
  const isManager = scope === 'manager';
  const svc = isManager ? managerService : customerService;
  const [filters, setFilters] = useState({ search: '', type: '', from: '', to: '', accountNumber: '' });
  const [page, setPage] = useState(0);
  const [selected, setSelected] = useState(null);
  const search = useDebounce(filters.search);
  const account = useDebounce(filters.accountNumber);

  const { data, loading, error, reload } = useFetch(
    () => svc.transactions({ search, type: filters.type, from: filters.from, to: filters.to, accountNumber: isManager ? account : undefined, page, size: 10 }),
    [search, account, filters.type, filters.from, filters.to, page],
  );
  const set = (k) => (e) => { setFilters({ ...filters, [k]: e.target.value }); setPage(0); };

  return (
    <>
      <PageHeader title="Transaction History" subtitle={isManager ? 'All transactions across customer accounts' : 'Your deposits, withdrawals and transfers'} />
      <div className="card mb-4 grid gap-3 p-4 sm:grid-cols-2 lg:grid-cols-5">
        <div className="relative lg:col-span-2">
          <Search className="pointer-events-none absolute left-3 top-3 h-4 w-4 text-slate-400" />
          <input className="input pl-9" placeholder="Search by transaction ID" value={filters.search} onChange={set('search')} />
        </div>
        <select className="input" value={filters.type} onChange={set('type')} aria-label="Type filter">
          <option value="">All types</option>
          {(isManager ? MANAGER_TYPES : CUSTOMER_TYPES).map((t) => <option key={t} value={t}>{isManager && t === 'TRANSFER_SENT' ? 'Transfer' : typeLabel(t)}</option>)}
        </select>
        <input type="date" className="input" value={filters.from} onChange={set('from')} aria-label="From date" />
        <input type="date" className="input" value={filters.to} onChange={set('to')} aria-label="To date" />
        {isManager && <input className="input sm:col-span-2 lg:col-span-2" placeholder="Filter by account number" inputMode="numeric" maxLength={12} value={filters.accountNumber} onChange={set('accountNumber')} />}
      </div>

      {loading && !data ? <PageLoader /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <div className="card overflow-hidden">
          {data.content.length === 0 ? <EmptyState icon={Receipt} title="No transactions found" text="Try changing your filters." /> : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[820px]">
                <thead className="bg-slate-50"><tr>{['Reference', 'Date', 'Type', 'Sender', 'Receiver', 'Amount', 'Status'].map((h) => <th key={h} className="th">{h}</th>)}</tr></thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((t) => (
                    <tr key={t.id} className="cursor-pointer hover:bg-slate-50" onClick={() => setSelected(t.id)}>
                      <td className="td font-mono text-xs">{t.reference}</td>
                      <td className="td whitespace-nowrap">{formatDateTime(t.createdAt)}</td>
                      <td className="td"><StatusBadge status={t.type} label={isManager && t.type === 'TRANSFER_SENT' ? 'Transfer' : typeLabel(t.type)} /></td>
                      <td className="td font-mono text-xs">{t.senderAccount ?? '-'}</td>
                      <td className="td font-mono text-xs">{t.receiverAccount ?? '-'}</td>
                      <td className={`td whitespace-nowrap font-semibold ${isManager ? '' : isCredit(t.type) ? 'text-emerald-600' : 'text-slate-800'}`}>{!isManager && (isCredit(t.type) ? '+ ' : '- ')}{formatCurrency(t.amount)}</td>
                      <td className="td"><StatusBadge status={t.status} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onChange={setPage} />
        </div>
      )}
      {selected && <TransactionDetail id={selected} scope={scope} onClose={() => setSelected(null)} />}
    </>
  );
}
