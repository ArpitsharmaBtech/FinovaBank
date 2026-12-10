import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import Spinner from '../../components/common/Spinner';
import { TextField } from '../../components/forms/Field';
import AuthLayout from '../../layouts/AuthLayout';
import { errorMessage } from '../../services/api';
import { authService } from '../../services/authService';
import { digitsOnly } from '../../utils/format';
import { ACCOUNT_RE } from '../../utils/validators';

export default function ForgotPassword() {
  const [acc, setAcc] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const submit = async (e) => {
    e.preventDefault();
    if (!ACCOUNT_RE.test(acc)) return toast.error('Enter your 12-digit account number');
    setLoading(true);
    try {
      const res = await authService.forgotPassword(acc);
      toast.success(res.message);
      navigate('/reset-password', { state: { accountNumber: acc, devOtp: res.devOtp } });
    } catch (err) { toast.error(errorMessage(err)); }
    finally { setLoading(false); }
  };

  return (
    <AuthLayout title="Forgot password" subtitle="We will send an OTP to the email address registered with your account.">
      <form onSubmit={submit} className="space-y-4">
        <TextField label="Account number" inputMode="numeric" value={acc} onChange={(e) => setAcc(digitsOnly(e.target.value, 12))} />
        <button className="btn-primary w-full" disabled={loading}>{loading && <Spinner className="h-4 w-4" />}Send OTP</button>
        <p className="text-center text-sm"><Link to="/login" className="font-semibold text-royal-600 hover:underline">Back to login</Link></p>
      </form>
    </AuthLayout>
  );
}
