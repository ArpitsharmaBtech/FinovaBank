import { useState } from 'react';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { toast } from 'sonner';
import Spinner from '../../components/common/Spinner';
import { TextField } from '../../components/forms/Field';
import { useAuth } from '../../context/AuthContext';
import AuthLayout from '../../layouts/AuthLayout';
import { errorMessage } from '../../services/api';
import { digitsOnly } from '../../utils/format';

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [params] = useSearchParams();
  const [mode, setMode] = useState('CUSTOMER');
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    if (!identifier.trim() || !password) return toast.error('Please fill in all fields');
    setLoading(true);
    try {
      const res = await login(identifier.trim(), password);
      const home = res.role === 'BANK_MANAGER' ? '/manager' : '/customer';
      const from = location.state?.from;
      navigate(from && from.startsWith(home) ? from : home, { replace: true });
    } catch (err) { toast.error(errorMessage(err)); }
    finally { setLoading(false); }
  };

  return (
    <AuthLayout title="Welcome back" subtitle="Log in to manage your banking.">
      {params.get('expired') && <p className="mb-4 rounded-xl bg-amber-50 p-3 text-sm text-amber-800">Your session expired. Please log in again.</p>}
      <div className="mb-5 grid grid-cols-2 rounded-xl bg-slate-100 p-1 text-sm font-semibold">
        {[['CUSTOMER', 'Customer'], ['MANAGER', 'Bank Manager']].map(([k, l]) => (
          <button key={k} type="button" onClick={() => { setMode(k); setIdentifier(''); }} className={`rounded-lg py-2 transition ${mode === k ? 'bg-white text-navy-900 shadow-sm' : 'text-slate-500'}`}>{l}</button>
        ))}
      </div>
      <form onSubmit={submit} className="space-y-4">
        {mode === 'CUSTOMER'
          ? <TextField label="Account number" inputMode="numeric" placeholder="12-digit account number" value={identifier} onChange={(e) => setIdentifier(digitsOnly(e.target.value, 12))} autoComplete="username" />
          : <TextField label="Manager email" type="email" placeholder="manager@yourbank.com" value={identifier} onChange={(e) => setIdentifier(e.target.value)} autoComplete="username" />}
        <TextField label="Password" type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" />
        {mode === 'CUSTOMER' && <div className="text-right"><Link to="/forgot-password" className="text-sm font-medium text-royal-600 hover:underline">Forgot password?</Link></div>}
        <button className="btn-primary w-full" disabled={loading}>{loading && <Spinner className="h-4 w-4" />}Log in</button>
      </form>
      <p className="mt-5 text-center text-sm text-slate-500">New to Finova? <Link to="/register" className="font-semibold text-royal-600 hover:underline">Open an account</Link></p>
    </AuthLayout>
  );
}
