import { useEffect, useState } from 'react';
import { toast } from 'sonner';
import Modal from '../../components/common/Modal';
import PageHeader from '../../components/common/PageHeader';
import Spinner, { ErrorBox, PageLoader } from '../../components/common/Spinner';
import StatusBadge from '../../components/common/StatusBadge';
import Field, { TextField } from '../../components/forms/Field';
import useFetch from '../../hooks/useFetch';
import { errorMessage, fieldErrors } from '../../services/api';
import { customerService } from '../../services/customerService';
import { digitsOnly, formatDate } from '../../utils/format';
import { EMAIL_RE, PIN_RE } from '../../utils/validators';

function EmailChange({ onClose, onDone }) {
  const [step, setStep] = useState(1);
  const [value, setValue] = useState('');
  const [otp, setOtp] = useState('');
  const [info, setInfo] = useState(null);
  const [busy, setBusy] = useState(false);

  const request = async (e) => {
    e.preventDefault();
    if (!EMAIL_RE.test(value)) return toast.error('Enter a valid email address');
    setBusy(true);
    try { setInfo(await customerService.requestEmailChange(value.trim())); setStep(2); }
    catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const verify = async (e) => {
    e.preventDefault();
    setBusy(true);
    try { const p = await customerService.verifyEmailChange(value.trim(), otp); toast.success('Email updated successfully'); onDone(p); }
    catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <Modal open onClose={onClose} title="Change email address">
      {step === 1 ? (
        <form onSubmit={request} className="space-y-4">
          <TextField label="New email address" type="email" value={value} onChange={(e) => setValue(e.target.value)} hint="An OTP will be emailed to this new address." />
          <button className="btn-primary w-full" disabled={busy}>{busy && <Spinner className="h-4 w-4" />}Send OTP</button>
        </form>
      ) : (
        <form onSubmit={verify} className="space-y-4">
          <p className="text-sm text-slate-600">{info?.message}. Check your inbox (and spam folder).</p>
          {info?.devOtp && <p className="rounded-xl bg-amber-50 p-3 text-xs text-amber-800">Development mode OTP: <b className="font-mono text-sm">{info.devOtp}</b></p>}
          <TextField label="OTP" inputMode="numeric" value={otp} onChange={(e) => setOtp(digitsOnly(e.target.value, 6))} />
          <button className="btn-primary w-full" disabled={busy || otp.length !== 6}>{busy && <Spinner className="h-4 w-4" />}Verify &amp; update</button>
        </form>
      )}
    </Modal>
  );
}

export default function Profile() {
  const { data, loading, error, reload } = useFetch(() => customerService.profile());
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState(null);
  const [errors, setErrors] = useState({});
  const [saving, setSaving] = useState(false);
  const [changeEmail, setChangeEmail] = useState(false);

  useEffect(() => {
    if (data) { setProfile(data); setForm({ address: data.address || '', city: data.city || '', state: data.state || '', pinCode: data.pinCode || '', gender: data.gender || '' }); }
  }, [data]);

  if (loading || !profile) return error ? <ErrorBox message={error} onRetry={reload} /> : <PageLoader />;

  const save = async (e) => {
    e.preventDefault();
    const errs = {};
    if (!form.address.trim()) errs.address = 'Address is required';
    if (!form.city.trim()) errs.city = 'City is required';
    if (!form.state.trim()) errs.state = 'State is required';
    if (!PIN_RE.test(form.pinCode)) errs.pinCode = 'Enter a valid 6-digit PIN code';
    setErrors(errs);
    if (Object.keys(errs).length) return;
    setSaving(true);
    try { setProfile(await customerService.updateProfile(form)); toast.success('Profile updated'); }
    catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setSaving(false); }
  };

  const info = [['Full name', profile.fullName], ['Date of birth', formatDate(profile.dateOfBirth)], ['Account number', <span key="a" className="font-mono">{profile.accountNumber}</span>], ['Account status', <StatusBadge key="s" status={profile.accountStatus} />], ['Member since', formatDate(profile.createdAt)]];

  return (
    <>
      <PageHeader title="Profile" subtitle="Manage your personal information" />
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card divide-y divide-slate-100">
          <div className="px-6 py-4 font-semibold">Personal information</div>
          {info.map(([k, v]) => <div key={k} className="grid gap-1 px-6 py-3.5 sm:grid-cols-3"><span className="text-sm text-slate-500">{k}</span><span className="text-sm font-medium sm:col-span-2">{v}</span></div>)}
          <div className="flex flex-wrap items-center justify-between gap-2 px-6 py-3.5"><div><p className="text-sm text-slate-500">Email</p><p className="text-sm font-medium">{profile.email}</p></div><button className="btn-outline btn-sm" onClick={() => setChangeEmail(true)}>Change</button></div>
        </div>
        <form onSubmit={save} className="card space-y-4 p-6" noValidate>
          <h2 className="font-semibold">Update address</h2>
          <TextField label="Full address" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} error={errors.address} />
          <div className="grid gap-4 sm:grid-cols-2">
            <TextField label="City" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} error={errors.city} />
            <TextField label="State" value={form.state} onChange={(e) => setForm({ ...form, state: e.target.value })} error={errors.state} />
            <TextField label="PIN code" inputMode="numeric" value={form.pinCode} onChange={(e) => setForm({ ...form, pinCode: digitsOnly(e.target.value, 6) })} error={errors.pinCode} />
            <Field label="Gender">
              <select className="input" value={form.gender} onChange={(e) => setForm({ ...form, gender: e.target.value })}><option value="">Prefer not to say</option><option>Male</option><option>Female</option><option>Other</option></select>
            </Field>
          </div>
          <button className="btn-primary" disabled={saving}>{saving && <Spinner className="h-4 w-4" />}Save changes</button>
        </form>
      </div>
      {changeEmail && <EmailChange onClose={() => setChangeEmail(false)} onDone={(p) => { setProfile(p); setChangeEmail(false); }} />}
    </>
  );
}
