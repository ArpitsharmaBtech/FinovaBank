import { Bell } from 'lucide-react';
import { useCallback, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { notificationService } from '../../services/notificationService';
import { formatDateTime } from '../../utils/format';

export default function NotificationBell({ basePath }) {
  const [data, setData] = useState({ content: [], unreadCount: 0 });
  const [open, setOpen] = useState(false);
  const ref = useRef(null);

  const load = useCallback(() => notificationService.list(0, 6).then(setData).catch(() => {}), []);

  useEffect(() => {
    load();
    const t = setInterval(load, 60000);
    return () => clearInterval(t);
  }, [load]);

  useEffect(() => {
    const close = (e) => ref.current && !ref.current.contains(e.target) && setOpen(false);
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const readAll = async () => { await notificationService.markAllRead(); load(); };
  const readOne = async (n) => { if (!n.read) { await notificationService.markRead(n.id); load(); } };

  return (
    <div className="relative" ref={ref}>
      <button onClick={() => { setOpen(!open); if (!open) load(); }} className="relative rounded-xl p-2 text-slate-600 hover:bg-slate-100" aria-label="Notifications">
        <Bell className="h-5 w-5" />
        {data.unreadCount > 0 && (
          <span className="absolute -right-0.5 -top-0.5 flex h-5 min-w-5 items-center justify-center rounded-full bg-red-500 px-1 text-[10px] font-bold text-white">
            {data.unreadCount > 99 ? '99+' : data.unreadCount}
          </span>
        )}
      </button>
      {open && (
        <div className="card absolute right-0 z-40 mt-2 w-80 max-w-[calc(100vw-2rem)] overflow-hidden">
          <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3">
            <p className="text-sm font-semibold">Notifications</p>
            {data.unreadCount > 0 && <button onClick={readAll} className="text-xs font-medium text-royal-600 hover:underline">Mark all read</button>}
          </div>
          <ul className="max-h-80 divide-y divide-slate-100 overflow-auto">
            {data.content.length === 0 && <li className="px-4 py-8 text-center text-sm text-slate-400">No notifications yet</li>}
            {data.content.map((n) => (
              <li key={n.id} onClick={() => readOne(n)} className={`cursor-pointer px-4 py-3 hover:bg-slate-50 ${n.read ? '' : 'bg-royal-50/40'}`}>
                <p className="text-sm font-medium text-slate-800">{n.title}</p>
                <p className="mt-0.5 line-clamp-2 text-xs text-slate-500">{n.message}</p>
                <p className="mt-1 text-[11px] text-slate-400">{formatDateTime(n.createdAt)}</p>
              </li>
            ))}
          </ul>
          <Link to={`${basePath}/notifications`} onClick={() => setOpen(false)} className="block border-t border-slate-100 px-4 py-2.5 text-center text-sm font-medium text-royal-600 hover:bg-slate-50">
            View all notifications
          </Link>
        </div>
      )}
    </div>
  );
}
