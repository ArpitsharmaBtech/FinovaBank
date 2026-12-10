import { ShieldCheck } from 'lucide-react';
import Logo from '../components/common/Logo';

export default function AuthLayout({ title, subtitle, children, wide = false }) {
  return (
    <div className="grid min-h-screen lg:grid-cols-[420px_1fr]">
      <aside className="relative hidden flex-col justify-between bg-navy-900 p-10 text-white lg:flex">
        <Logo light />
        <div>
          <h2 className="text-3xl font-bold leading-tight text-white">Banking Made Smarter.<br />Banking Made Secure.</h2>
          <p className="mt-4 text-sm leading-relaxed text-white/70">OTP-verified onboarding, encrypted credentials and a full audit trail on every transaction.</p>
        </div>
        <p className="flex items-center gap-2 text-xs text-white/50"><ShieldCheck className="h-4 w-4 text-accent-500" />Protected by JWT authentication and BCrypt hashing</p>
      </aside>
      <main className="flex items-center justify-center px-4 py-10 sm:px-8">
        <div className={`w-full ${wide ? 'max-w-2xl' : 'max-w-md'}`}>
          <div className="mb-8 lg:hidden"><Logo /></div>
          <h1 className="text-2xl font-bold">{title}</h1>
          {subtitle && <p className="mb-6 mt-1.5 text-sm text-slate-500">{subtitle}</p>}
          <div className="card p-6 sm:p-8">{children}</div>
        </div>
      </main>
    </div>
  );
}
