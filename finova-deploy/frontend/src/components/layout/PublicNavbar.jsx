import { Menu, X } from 'lucide-react';
import { useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import Logo from '../common/Logo';

const links = [{ to: '/', label: 'Home', end: true }, { to: '/about', label: 'About' }, { to: '/features', label: 'Features' }, { to: '/contact', label: 'Contact' }];

export default function PublicNavbar() {
  const [open, setOpen] = useState(false);
  const cls = ({ isActive }) => `text-sm font-medium transition ${isActive ? 'text-royal-600' : 'text-slate-600 hover:text-navy-900'}`;
  return (
    <header className="sticky top-0 z-30 border-b border-slate-200/70 bg-white/90 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        <Logo />
        <nav className="hidden items-center gap-8 md:flex">
          {links.map((l) => <NavLink key={l.to} to={l.to} end={l.end} className={cls}>{l.label}</NavLink>)}
        </nav>
        <div className="hidden items-center gap-3 md:flex">
          <Link to="/login" className="btn-outline">Login</Link>
          <Link to="/register" className="btn-primary">Get Started</Link>
        </div>
        <button className="rounded-xl p-2 md:hidden" onClick={() => setOpen(!open)} aria-label="Toggle menu">{open ? <X className="h-6 w-6" /> : <Menu className="h-6 w-6" />}</button>
      </div>
      {open && (
        <div className="space-y-1 border-t border-slate-100 bg-white px-4 py-3 md:hidden">
          {links.map((l) => <NavLink key={l.to} to={l.to} end={l.end} onClick={() => setOpen(false)} className={({ isActive }) => `block rounded-lg px-3 py-2 text-sm font-medium ${isActive ? 'bg-royal-50 text-royal-600' : 'text-slate-700'}`}>{l.label}</NavLink>)}
          <div className="flex gap-3 pt-2">
            <Link to="/login" className="btn-outline flex-1" onClick={() => setOpen(false)}>Login</Link>
            <Link to="/register" className="btn-primary flex-1" onClick={() => setOpen(false)}>Get Started</Link>
          </div>
        </div>
      )}
    </header>
  );
}
