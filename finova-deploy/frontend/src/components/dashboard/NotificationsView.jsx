import { Bell, CheckCheck } from 'lucide-react';
import { useState } from 'react';
import { toast } from 'sonner';
import useFetch from '../../hooks/useFetch';
import { errorMessage } from '../../services/api';
import { notificationService } from '../../services/notificationService';
import { formatDateTime } from '../../utils/format';
import EmptyState from '../common/EmptyState';
import PageHeader from '../common/PageHeader';
import Pagination from '../common/Pagination';
import { ErrorBox, PageLoader } from '../common/Spinner';

export default function NotificationsView() {
  const [page, setPage] = useState(0);
  const { data, loading, error, reload } = useFetch(() => notificationService.list(page, 10), [page]);

  const act = async (fn) => { try { await fn(); reload(); } catch (e) { toast.error(errorMessage(e)); } };

  return (
    <>
      <PageHeader title="Notifications" subtitle="Your account activity and alerts"
        action={data?.unreadCount > 0 && (
          <button className="btn-outline" onClick={() => act(() => notificationService.markAllRead())}><CheckCheck className="h-4 w-4" />Mark all as read</button>
        )} />
      {loading && !data ? <PageLoader /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <div className="card overflow-hidden">
          {data.content.length === 0 ? <EmptyState icon={Bell} title="No notifications" text="You will see account activity here." /> : (
            <ul className="divide-y divide-slate-100">
              {data.content.map((n) => (
                <li key={n.id} className={`flex items-start gap-4 px-5 py-4 ${n.read ? '' : 'bg-royal-50/40'}`}>
                  <span className={`mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full ${n.read ? 'bg-slate-300' : 'bg-royal-600'}`} />
                  <div className="min-w-0 flex-1">
                    <p className="font-semibold text-slate-800">{n.title}</p>
                    <p className="mt-0.5 text-sm text-slate-600">{n.message}</p>
                    <p className="mt-1 text-xs text-slate-400">{formatDateTime(n.createdAt)}</p>
                  </div>
                  {!n.read && <button className="btn-outline btn-sm" onClick={() => act(() => notificationService.markRead(n.id))}>Mark read</button>}
                </li>
              ))}
            </ul>
          )}
          <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onChange={setPage} />
        </div>
      )}
    </>
  );
}
