import { Menu } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import NotificationBell from './NotificationBell';

export default function Topbar({ onMenu, basePath }) {
  const { user } = useAuth();
  const initials = (user?.fullName || '?').split(' ').map((p) => p[0]).slice(0, 2).join('').toUpperCase();
  return (
    <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-slate-200 bg-white/90 px-4 backdrop-blur sm:px-6 lg:px-8">
      <button className="rounded-xl p-2 text-slate-600 hover:bg-slate-100 lg:hidden" onClick={onMenu} aria-label="Open menu"><Menu className="h-5 w-5" /></button>
      <div className="hidden lg:block" />
      <div className="flex items-center gap-3">
        <NotificationBell basePath={basePath} />
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-full bg-navy-900 text-xs font-bold text-white">{initials}</div>
          <div className="hidden leading-tight sm:block">
            <p className="text-sm font-semibold text-navy-900">{user?.fullName}</p>
            <p className="text-xs text-slate-500">{user?.role === 'BANK_MANAGER' ? 'Bank Manager' : `A/C ${user?.accountNumber ?? ''}`}</p>
          </div>
        </div>
      </div>
    </header>
  );
}
