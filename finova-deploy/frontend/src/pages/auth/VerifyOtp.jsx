import { CheckCircle2, Copy } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { toast } from 'sonner';
import Spinner from '../../components/common/Spinner';
import { TextField } from '../../components/forms/Field';
import AuthLayout from '../../layouts/AuthLayout';
import { errorMessage } from '../../services/api';
import { authService } from '../../services/authService';
import { digitsOnly } from '../../utils/format';

export default function VerifyOtp() {
  const { state } = useLocation();
  const [otp, setOtp] = useState('');
  const [devOtp, setDevOtp] = useState(state?.devOtp);
  const [loading, setLoading] = useState(false);
  const [cooldown, setCooldown] = useState(30);
  const [done, setDone] = useState(null);

  useEffect(() => {
    if (cooldown <= 0) return undefined;
    const t = setTimeout(() => setCooldown((c) => c - 1), 1000);
    return () => clearTimeout(t);
  }, [cooldown]);

  if (!state?.email) return <Navigate to="/register" replace />;

  const verify = async (e) => {
    e.preventDefault();
    if (otp.length !== 6) return toast.error('Enter the 6-digit OTP');
    setLoading(true);
    try { setDone(await authService.verifyOtp({ email: state.email, otp })); }
    catch (err) { toast.error(errorMessage(err)); }
    finally { setLoading(false); }
  };

  const resend = async () => {
    try {
      const res = await authService.resendOtp(state.email);
      setDevOtp(res.devOtp); setCooldown(30); setOtp('');
      toast.success('A new OTP has been sent');
    } catch (err) { toast.error(errorMessage(err)); }
  };

  if (done) {
    return (
      <AuthLayout title="Account created" subtitle="Your email address has been verified.">
        <div className="text-center">
          <CheckCircle2 className="mx-auto h-12 w-12 text-accent-600" />
          <p className="mt-3 text-sm text-slate-600">Welcome, <b>{done.fullName}</b>. Your Finova account number is</p>
          <div className="mx-auto mt-3 flex w-fit items-center gap-3 rounded-xl bg-navy-900 px-5 py-3 font-mono text-xl tracking-widest text-white">
            {done.accountNumber}
            <button aria-label="Copy account number" onClick={() => { navigator.clipboard?.writeText(done.accountNumber); toast.success('Copied'); }}><Copy className="h-4 w-4 text-white/70" /></button>
          </div>
          <p className="mt-4 rounded-xl bg-amber-50 p-3 text-sm text-amber-800">Status: <b>{done.status}</b>. A bank manager must approve your application before you can log in. You will receive a notification once it is reviewed.</p>
          <Link to="/login" className="btn-primary mt-6 w-full">Go to login</Link>
        </div>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout title="Verify your email" subtitle={`Enter the 6-digit OTP we emailed to ${state.masked || state.email}. It expires in 5 minutes. Check your spam folder too.`}>
      {devOtp && <div className="mb-4 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">Development mode: your OTP is <b className="font-mono text-sm">{devOtp}</b> (also printed in the backend console, no email is sent in this mode).</div>}
      <form onSubmit={verify} className="space-y-4">
        <TextField label="One-time password" inputMode="numeric" autoFocus maxLength={6} className="" placeholder="------" value={otp} onChange={(e) => setOtp(digitsOnly(e.target.value, 6))} />
        <button className="btn-primary w-full" disabled={loading}>{loading && <Spinner className="h-4 w-4" />}Verify &amp; create account</button>
        <p className="text-center text-sm text-slate-500">
          Did not receive it?{' '}
          {cooldown > 0 ? <span>Resend in {cooldown}s</span> : <button type="button" onClick={resend} className="font-semibold text-royal-600 hover:underline">Resend OTP</button>}
        </p>
      </form>
    </AuthLayout>
  );
}
