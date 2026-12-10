import { ArrowLeftRight, Bell, FileText, Lock, ShieldCheck, Mail, UserCheck, UserPlus, Wallet, KeyRound } from 'lucide-react';
import { Link } from 'react-router-dom';

const features = [
  { icon: Wallet, title: 'Instant account number', text: 'A unique 12-digit account is generated the moment your email is verified.' },
  { icon: ArrowLeftRight, title: 'Secure transfers', text: 'Send money to any Finova account. Debit and credit happen atomically.' },
  { icon: FileText, title: 'Statements on demand', text: 'Download your account statement as PDF or CSV for any date range.' },
  { icon: Bell, title: 'Real-time alerts', text: 'In-app and email notifications for every deposit, withdrawal and transfer.' },
  { icon: Mail, title: 'OTP verification', text: 'Email-verified onboarding and sensitive profile changes.' },
  { icon: UserCheck, title: 'Manager oversight', text: 'Every new account is reviewed and approved by a bank manager.' },
];

const steps = [
  { n: '1', title: 'Register', text: 'Share your details and set a strong password.' },
  { n: '2', title: 'Verify OTP', text: 'Confirm your email with an OTP and get your account number.' },
  { n: '3', title: 'Get approved', text: 'A bank manager reviews and activates your account.' },
  { n: '4', title: 'Start banking', text: 'Log in, check your balance and transfer money.' },
];

export default function Landing() {
  return (
    <>
      <section className="bg-navy-900 text-white">
        <div className="mx-auto grid max-w-7xl items-center gap-12 px-4 py-20 sm:px-6 lg:grid-cols-2 lg:px-8 lg:py-28">
          <div>
            <p className="mb-4 inline-block rounded-full bg-white/10 px-3 py-1 text-xs font-semibold tracking-wide text-accent-100">Smart Digital Banking &amp; Financial Management</p>
            <h1 className="text-4xl font-extrabold leading-[1.1] text-white sm:text-5xl lg:text-6xl">Banking Made Smarter. <span className="text-accent-500">Banking Made Secure.</span></h1>
            <p className="mt-6 max-w-xl text-lg leading-relaxed text-white/70">Open an account in minutes, move money to other Finova customers instantly and keep a complete, tamper-proof record of every transaction.</p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/register" className="btn-accent px-6 py-3 text-base">Get Started</Link>
              <Link to="/login" className="btn border border-white/30 px-6 py-3 text-base text-white hover:bg-white/10">Login</Link>
            </div>
          </div>
          <div className="relative mx-auto w-full max-w-md">
            <div className="absolute -inset-4 rounded-[2rem] bg-royal-600/30 blur-2xl" />
            <div className="relative aspect-[1.6] rounded-3xl border border-white/10 bg-gradient-to-br from-royal-600 to-navy-800 p-7 shadow-2xl">
              <div className="flex items-center justify-between"><span className="text-lg font-extrabold tracking-tight">FINO<span className="text-accent-500">VA</span></span><ShieldCheck className="h-6 w-6 text-accent-500" /></div>
              <div className="mt-10 h-8 w-12 rounded-md bg-gradient-to-br from-amber-200 to-amber-400" />
              <p className="mt-6 font-mono text-lg tracking-[0.3em] text-white/80">•••• •••• ••••</p>
              <p className="absolute bottom-7 left-7 text-xs uppercase tracking-widest text-white/60">Finova Savings Account</p>
            </div>
          </div>
        </div>
      </section>

      <section className="mx-auto max-w-7xl px-4 py-20 sm:px-6 lg:px-8">
        <div className="mx-auto max-w-2xl text-center"><h2 className="text-3xl font-bold">Everything you need from a bank</h2><p className="mt-3 text-slate-500">Built around accuracy, accountability and ease of use.</p></div>
        <div className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {features.map(({ icon: Icon, title, text }) => (
            <div key={title} className="card p-6 transition hover:-translate-y-0.5 hover:shadow-lg">
              <span className="inline-flex rounded-xl bg-royal-50 p-2.5 text-royal-600"><Icon className="h-5 w-5" /></span>
              <h3 className="mt-4 text-lg font-semibold">{title}</h3>
              <p className="mt-1.5 text-sm leading-relaxed text-slate-500">{text}</p>
            </div>
          ))}
        </div>
      </section>

      <section className="bg-white">
        <div className="mx-auto grid max-w-7xl items-center gap-12 px-4 py-20 sm:px-6 lg:grid-cols-2 lg:px-8">
          <div>
            <h2 className="text-3xl font-bold">Security is not a feature. It is the foundation.</h2>
            <p className="mt-3 text-slate-500">Every request is authenticated and every action is authorised on the server.</p>
          </div>
          <ul className="grid gap-4 sm:grid-cols-2">
            {[[Lock, 'Hashed credentials', 'Passwords are stored with BCrypt. OTPs are never stored in plain text.'], [KeyRound, 'JWT sessions', 'Short-lived tokens with role-based access control.'], [ShieldCheck, 'Ownership checks', 'You can only ever see your own account data.'], [UserPlus, 'Full audit trail', 'Sensitive actions are logged and transactions are immutable.']].map(([Icon, t, d]) => (
              <li key={t} className="rounded-2xl border border-slate-200 p-5"><Icon className="h-5 w-5 text-accent-600" /><p className="mt-3 font-semibold text-navy-900">{t}</p><p className="mt-1 text-sm text-slate-500">{d}</p></li>
            ))}
          </ul>
        </div>
      </section>

      <section className="mx-auto max-w-7xl px-4 py-20 sm:px-6 lg:px-8">
        <h2 className="text-center text-3xl font-bold">How it works</h2>
        <div className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {steps.map((s) => (
            <div key={s.n} className="card p-6"><span className="flex h-9 w-9 items-center justify-center rounded-full bg-navy-900 text-sm font-bold text-white">{s.n}</span><h3 className="mt-4 font-semibold">{s.title}</h3><p className="mt-1 text-sm text-slate-500">{s.text}</p></div>
          ))}
        </div>
        <div className="mt-14 rounded-3xl bg-navy-900 p-10 text-center text-white">
          <h2 className="text-2xl font-bold text-white">Ready to bank smarter?</h2>
          <Link to="/register" className="btn-accent mt-6 px-6 py-3">Open your account</Link>
        </div>
      </section>
    </>
  );
}
