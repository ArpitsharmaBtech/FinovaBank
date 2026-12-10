import { useState } from 'react';
import { toast } from 'sonner';
import PageHeader from '../../components/common/PageHeader';
import Spinner from '../../components/common/Spinner';
import { TextField } from '../../components/forms/Field';
import { errorMessage, fieldErrors } from '../../services/api';
import { customerService } from '../../services/customerService';
import { PASSWORD_HINT, validatePasswordChange } from '../../utils/validators';

const empty = { currentPassword: '', newPassword: '', confirmPassword: '' };

export default function ChangePassword() {
  const [form, setForm] = useState(empty);
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    const errs = validatePasswordChange(form);
    setErrors(errs);
    if (Object.keys(errs).length) return;
    setLoading(true);
    try { const r = await customerService.changePassword(form); toast.success(r.message); setForm(empty); }
    catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setLoading(false); }
  };

  return (
    <>
      <PageHeader title="Change Password" subtitle="Use a strong password you do not use elsewhere" />
      <form onSubmit={submit} className="card max-w-lg space-y-4 p-6" noValidate>
        <TextField label="Current password" type="password" value={form.currentPassword} onChange={set('currentPassword')} error={errors.currentPassword} autoComplete="current-password" />
        <TextField label="New password" type="password" value={form.newPassword} onChange={set('newPassword')} error={errors.newPassword} hint={PASSWORD_HINT} autoComplete="new-password" />
        <TextField label="Confirm new password" type="password" value={form.confirmPassword} onChange={set('confirmPassword')} error={errors.confirmPassword} autoComplete="new-password" />
        <button className="btn-primary" disabled={loading}>{loading && <Spinner className="h-4 w-4" />}Update password</button>
      </form>
    </>
  );
}
