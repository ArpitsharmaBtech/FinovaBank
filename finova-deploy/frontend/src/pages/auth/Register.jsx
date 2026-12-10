import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import Spinner from '../../components/common/Spinner';
import Field, { TextField } from '../../components/forms/Field';
import AuthLayout from '../../layouts/AuthLayout';
import { errorMessage, fieldErrors } from '../../services/api';
import { authService } from '../../services/authService';
import { digitsOnly } from '../../utils/format';
import { PASSWORD_HINT, validateRegistration } from '../../utils/validators';

const empty = { fullName: '', email: '', dateOfBirth: '', gender: '', address: '', city: '', state: '', pinCode: '', password: '', confirmPassword: '' };

export default function Register() {
  const [form, setForm] = useState(empty);
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const set = (k, transform) => (e) => setForm({ ...form, [k]: transform ? transform(e.target.value) : e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    const errs = validateRegistration(form);
    setErrors(errs);
    if (Object.keys(errs).length) return;
    setLoading(true);
    try {
      const res = await authService.register({ ...form, fullName: form.fullName.trim(), email: form.email.trim() });
      toast.success(res.message);
      navigate('/verify-otp', { state: { email: form.email.trim().toLowerCase(), masked: res.maskedEmail, devOtp: res.devOtp } });
    } catch (err) {
      setErrors(fieldErrors(err));
      toast.error(errorMessage(err));
    } finally { setLoading(false); }
  };

  return (
    <AuthLayout wide title="Open your Finova account" subtitle="Fill in your details. We will email you an OTP to verify your email address.">
      <form onSubmit={submit} className="grid gap-4 sm:grid-cols-2" noValidate>
        <TextField className="sm:col-span-2" label="Full name" value={form.fullName} onChange={set('fullName')} error={errors.fullName} autoComplete="name" />
        <TextField className="sm:col-span-2" label="Email address (OTP will be sent here)" type="email" value={form.email} onChange={set('email')} error={errors.email} autoComplete="email" />
        <TextField label="Date of birth" type="date" value={form.dateOfBirth} onChange={set('dateOfBirth')} error={errors.dateOfBirth} />
        <Field label="Gender (optional)">
          <select className="input" value={form.gender} onChange={set('gender')}>
            <option value="">Prefer not to say</option><option>Male</option><option>Female</option><option>Other</option>
          </select>
        </Field>
        <TextField className="sm:col-span-2" label="Full address" value={form.address} onChange={set('address')} error={errors.address} autoComplete="street-address" />
        <TextField label="City" value={form.city} onChange={set('city')} error={errors.city} />
        <TextField label="State" value={form.state} onChange={set('state')} error={errors.state} />
        <TextField label="PIN code" inputMode="numeric" value={form.pinCode} onChange={set('pinCode', (v) => digitsOnly(v, 6))} error={errors.pinCode} />
        <div className="hidden sm:block" />
        <TextField label="Password" type="password" value={form.password} onChange={set('password')} error={errors.password} hint={PASSWORD_HINT} autoComplete="new-password" />
        <TextField label="Confirm password" type="password" value={form.confirmPassword} onChange={set('confirmPassword')} error={errors.confirmPassword} autoComplete="new-password" />
        <button className="btn-primary sm:col-span-2" disabled={loading}>{loading && <Spinner className="h-4 w-4" />}Send OTP &amp; continue</button>
        <p className="text-center text-sm text-slate-500 sm:col-span-2">Already have an account? <Link to="/login" className="font-semibold text-royal-600 hover:underline">Log in</Link></p>
      </form>
    </AuthLayout>
  );
}
