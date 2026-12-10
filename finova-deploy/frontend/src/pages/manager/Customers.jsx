import { ArrowDown, ArrowUp, Ban, Check, Eye, Search, Unlock, Users, X } from 'lucide-react';
import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { toast } from 'sonner';
import ConfirmModal from '../../components/common/ConfirmModal';
import EmptyState from '../../components/common/EmptyState';
import Modal from '../../components/common/Modal';
import PageHeader from '../../components/common/PageHeader';
import Pagination from '../../components/common/Pagination';
import Spinner, { ErrorBox, PageLoader } from '../../components/common/Spinner';
import StatusBadge from '../../components/common/StatusBadge';
import useDebounce from '../../hooks/useDebounce';
import useFetch from '../../hooks/useFetch';
import { errorMessage } from '../../services/api';
import { managerService } from '../../services/managerService';
import { formatCurrency, formatDate, formatDateTime } from '../../utils/format';

const COLUMNS = [['name', 'Customer'], ['accountNumber', 'Account No.'], [null, 'Email'], ['status', 'Status'], ['balance', 'Balance'], ['registered', 'Registered'], [null, 'Actions']];

function CustomerDetail({ accountNumber, onClose }) {
  const { data: c, loading, error } = useFetch(() => managerService.customer(accountNumber), [accountNumber]);
  const rows = c && [['Name', c.fullName], ['Account number', c.accountNumber], ['Account type', c.accountType], ['Status', <StatusBadge key="s" status={c.status} />], ['Balance', formatCurrency(c.balance)], ['Email', c.email], ['Date of birth', formatDate(c.dateOfBirth)], ['Gender', c.gender || '-'], ['Address', [c.address, c.city, c.state, c.pinCode].filter(Boolean).join(', ')], ['Registered', formatDateTime(c.registeredAt)], ['Application', c.applicationStatus || '-'], ['Rejection reason', c.rejectionReason || '-']];
  return (
    <Modal open onClose={onClose} title="Customer details" wide>
      {loading ? <PageLoader /> : error ? <ErrorBox message={error} /> : (
        <dl className="divide-y divide-slate-100">{rows.map(([k, v]) => <div key={k} className="grid gap-1 py-2.5 sm:grid-cols-3"><dt className="text-sm text-slate-500">{k}</dt><dd className="text-sm font-medium sm:col-span-2">{v}</dd></div>)}</dl>
      )}
    </Modal>
  );
}

export default function Customers() {
  const [params] = useSearchParams();
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState(params.get('status') || '');
  const [sort, setSort] = useState({ by: 'registered', dir: 'desc' });
  const [page, setPage] = useState(0);
  const [detail, setDetail] = useState(null);
  const [action, setAction] = useState(null); // { type, customer }
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const q = useDebounce(search);

  const { data, loading, error, reload } = useFetch(
    () => managerService.customers({ search: q, status, page, size: 10, sortBy: sort.by, direction: sort.dir }),
    [q, status, page, sort.by, sort.dir],
  );

  const toggleSort = (key) => { if (!key) return; setSort((s) => ({ by: key, dir: s.by === key && s.dir === 'asc' ? 'desc' : 'asc' })); setPage(0); };

  const COPY = {
    approve: { title: 'Approve account', text: 'The customer will be able to log in and use banking features.', btn: 'Approve', fn: (c) => managerService.approve(c.userId) },
    reject: { title: 'Reject application', text: 'The customer will be notified that the application was rejected.', btn: 'Reject', danger: true, fn: (c) => managerService.reject(c.userId, reason.trim() || undefined) },
    block: { title: 'Block account', text: 'The customer will not be able to transfer money.', btn: 'Block', danger: true, fn: (c) => managerService.block(c.userId) },
    unblock: { title: 'Unblock account', text: 'The account will become active again.', btn: 'Unblock', fn: (c) => managerService.unblock(c.userId) },
  };

  const run = async () => {
    setBusy(true);
    try { await COPY[action.type].fn(action.customer); toast.success('Account updated'); setAction(null); setReason(''); reload(); }
    catch (e) { toast.error(errorMessage(e)); } finally { setBusy(false); }
  };

  const Btn = ({ type, c, icon: Icon, label, cls }) => (
    <button title={label} aria-label={label} className={`rounded-lg p-1.5 ${cls}`} onClick={() => setAction({ type, customer: c })}><Icon className="h-4 w-4" /></button>
  );

  return (
    <>
      <PageHeader title="Customers" subtitle="Review applications and manage customer accounts" />
      <div className="card mb-4 grid gap-3 p-4 sm:grid-cols-3">
        <div className="relative sm:col-span-2">
          <Search className="pointer-events-none absolute left-3 top-3 h-4 w-4 text-slate-400" />
          <input className="input pl-9" placeholder="Search by name, email or account number" value={search} onChange={(e) => { setSearch(e.target.value); setPage(0); }} />
        </div>
        <select className="input" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }} aria-label="Status filter">
          <option value="">All statuses</option>{['PENDING', 'ACTIVE', 'BLOCKED', 'REJECTED'].map((s) => <option key={s}>{s}</option>)}
        </select>
      </div>

      {loading && !data ? <PageLoader /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <div className="card overflow-hidden">
          {data.content.length === 0 ? <EmptyState icon={Users} title="No customers found" text="Try a different search or filter." /> : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[880px]">
                <thead className="bg-slate-50"><tr>
                  {COLUMNS.map(([key, label]) => (
                    <th key={label} className={`th ${key ? 'cursor-pointer select-none' : ''}`} onClick={() => toggleSort(key)}>
                      <span className="inline-flex items-center gap-1">{label}{sort.by === key && (sort.dir === 'asc' ? <ArrowUp className="h-3 w-3" /> : <ArrowDown className="h-3 w-3" />)}</span>
                    </th>
                  ))}
                </tr></thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((c) => (
                    <tr key={c.userId} className="hover:bg-slate-50">
                      <td className="td font-medium text-navy-900">{c.fullName}</td>
                      <td className="td font-mono text-xs">{c.accountNumber}</td>
                      <td className="td">{c.email}</td>
                      <td className="td"><StatusBadge status={c.status} /></td>
                      <td className="td whitespace-nowrap">{formatCurrency(c.balance)}</td>
                      <td className="td whitespace-nowrap">{formatDate(c.registeredAt)}</td>
                      <td className="td"><div className="flex gap-1">
                        <button title="View details" aria-label="View details" className="rounded-lg p-1.5 text-slate-600 hover:bg-slate-100" onClick={() => setDetail(c.accountNumber)}><Eye className="h-4 w-4" /></button>
                        {c.status === 'PENDING' && <><Btn type="approve" c={c} icon={Check} label="Approve" cls="text-emerald-600 hover:bg-emerald-50" /><Btn type="reject" c={c} icon={X} label="Reject" cls="text-red-600 hover:bg-red-50" /></>}
                        {c.status === 'ACTIVE' && <Btn type="block" c={c} icon={Ban} label="Block" cls="text-red-600 hover:bg-red-50" />}
                        {c.status === 'BLOCKED' && <Btn type="unblock" c={c} icon={Unlock} label="Unblock" cls="text-emerald-600 hover:bg-emerald-50" />}
                      </div></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onChange={setPage} />
        </div>
      )}

      {detail && <CustomerDetail accountNumber={detail} onClose={() => setDetail(null)} />}
      {action && (
        <ConfirmModal open title={COPY[action.type].title} confirmText={COPY[action.type].btn} danger={COPY[action.type].danger} loading={busy}
          message={`${action.customer.fullName} (${action.customer.accountNumber}). ${COPY[action.type].text}`} onConfirm={run} onClose={() => { setAction(null); setReason(''); }}>
          {action.type === 'reject' && <div className="mt-4"><label className="label">Reason (optional)</label><textarea className="input" rows={3} maxLength={255} value={reason} onChange={(e) => setReason(e.target.value)} /></div>}
          {busy && <Spinner className="hidden" />}
        </ConfirmModal>
      )}
    </>
  );
}
