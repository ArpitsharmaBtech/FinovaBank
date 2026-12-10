import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import Spinner from '../../components/common/Spinner';
import { TextField } from '../../components/forms/Field';
import AuthLayout from '../../layouts/AuthLayout';
import { errorMessage, fieldErrors } from '../../services/api';
import { authService } from '../../services/authService';
import { digitsOnly } from '../../utils/format';
import { PASSWORD_HINT, PASSWORD_RE } from '../../utils/validators';

export default function ResetPassword() {
  const { state } = useLocation();
  const navigate = useNavigate();
  const [form, setForm] = useState({ otp: '', newPassword: '', confirmPassword: '' });
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  if (!state?.accountNumber) return <Navigate to="/forgot-password" replace />;

  const submit = async (e) => {
    e.preventDefault();
    const errs = {};
    if (form.otp.length !== 6) errs.otp = 'Enter the 6-digit OTP';
    if (!PASSWORD_RE.test(form.newPassword)) errs.newPassword = `Password needs ${PASSWORD_HINT}`;
    if (form.newPassword !== form.confirmPassword) errs.confirmPassword = 'Passwords do not match';
    setErrors(errs);
    if (Object.keys(errs).length) return;
    setLoading(true);
    try {
      const res = await authService.resetPassword({ accountNumber: state.accountNumber, ...form });
      toast.success(res.message);
      navigate('/login', { replace: true });
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); }
    finally { setLoading(false); }
  };

  return (
    <AuthLayout title="Reset password" subtitle="Enter the OTP emailed to your registered email address and choose a new password.">
      {state.devOtp && <div className="mb-4 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">Development mode: your OTP is <b className="font-mono text-sm">{state.devOtp}</b></div>}
      <form onSubmit={submit} className="space-y-4" noValidate>
        <TextField label="OTP" inputMode="numeric" value={form.otp} onChange={(e) => setForm({ ...form, otp: digitsOnly(e.target.value, 6) })} error={errors.otp} />
        <TextField label="New password" type="password" value={form.newPassword} onChange={(e) => setForm({ ...form, newPassword: e.target.value })} error={errors.newPassword} hint={PASSWORD_HINT} autoComplete="new-password" />
        <TextField label="Confirm new password" type="password" value={form.confirmPassword} onChange={(e) => setForm({ ...form, confirmPassword: e.target.value })} error={errors.confirmPassword} autoComplete="new-password" />
        <button className="btn-primary w-full" disabled={loading}>{loading && <Spinner className="h-4 w-4" />}Reset password</button>
        <p className="text-center text-sm"><Link to="/login" className="font-semibold text-royal-600 hover:underline">Back to login</Link></p>
      </form>
    </AuthLayout>
  );
}
