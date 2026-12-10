import { CheckCircle2, UserCheck } from 'lucide-react';
import { useRef, useState } from 'react';
import { toast } from 'sonner';
import ConfirmModal from '../../components/common/ConfirmModal';
import PageHeader from '../../components/common/PageHeader';
import Spinner from '../../components/common/Spinner';
import Field, { TextField } from '../../components/forms/Field';
import { errorMessage } from '../../services/api';
import { customerService } from '../../services/customerService';
import { digitsOnly, formatCurrency, newIdempotencyKey } from '../../utils/format';
import { ACCOUNT_RE, validateAmount } from '../../utils/validators';

const empty = { recipient: '', amount: '', description: '', password: '' };

export default function Transfer() {
  const [form, setForm] = useState(empty);
  const [errors, setErrors] = useState({});
  const [beneficiary, setBeneficiary] = useState(null);
  const [looking, setLooking] = useState(false);
  const [confirm, setConfirm] = useState(false);
  const [sending, setSending] = useState(false);
  const [receipt, setReceipt] = useState(null);
  const keyRef = useRef(newIdempotencyKey());

  // A new key per distinct form content: a retry of the SAME request reuses the key (no double transfer).
  const update = (k, v) => { setForm((f) => ({ ...f, [k]: v })); keyRef.current = newIdempotencyKey(); };

  const lookup = async () => {
    if (!ACCOUNT_RE.test(form.recipient)) return setErrors({ recipient: 'Enter a 12-digit account number' });
    setLooking(true); setErrors({}); setBeneficiary(null);
    try { setBeneficiary(await customerService.beneficiary(form.recipient)); }
    catch (e) { setErrors({ recipient: errorMessage(e) }); }
    finally { setLooking(false); }
  };

  const review = (e) => {
    e.preventDefault();
    const errs = {};
    if (!beneficiary) errs.recipient = 'Verify the recipient first';
    const amountErr = validateAmount(form.amount, 1000000);
    if (amountErr) errs.amount = amountErr;
    if (!form.password) errs.password = 'Enter your password to confirm';
    setErrors(errs);
    if (Object.keys(errs).length === 0) setConfirm(true);
  };

  const send = async () => {
    setSending(true);
    try {
      const res = await customerService.transfer({ recipientAccountNumber: form.recipient, amount: form.amount, description: form.description || undefined, confirmPassword: form.password }, keyRef.current);
      setReceipt(res); setConfirm(false);
      setForm(empty); setBeneficiary(null); keyRef.current = newIdempotencyKey();
      toast.success('Transfer successful');
    } catch (e) { toast.error(errorMessage(e)); setConfirm(false); }
    finally { setSending(false); }
  };

  if (receipt) {
    return (
      <>
        <PageHeader title="Money Transfer" />
        <div className="card max-w-lg p-8 text-center">
          <CheckCircle2 className="mx-auto h-14 w-14 text-accent-600" />
          <h2 className="mt-3 text-xl font-bold">Transfer successful</h2>
          <p className="mt-1 text-3xl font-extrabold text-navy-900">{formatCurrency(receipt.amount)}</p>
          <p className="mt-1 text-sm text-slate-500">sent to {receipt.receiverName} ({receipt.receiverAccount})</p>
          <p className="mt-4 text-xs text-slate-400">Reference ID</p>
          <p className="font-mono text-sm font-semibold">{receipt.reference}</p>
          <button className="btn-primary mt-6" onClick={() => setReceipt(null)}>Make another transfer</button>
        </div>
      </>
    );
  }

  return (
    <>
      <PageHeader title="Money Transfer" subtitle="Send money to any active Finova account" />
      <form onSubmit={review} className="card max-w-lg space-y-4 p-6" noValidate>
        <Field label="Recipient account number" error={errors.recipient}>
          <div className="flex gap-2">
            <input className={`input ${errors.recipient ? 'input-error' : ''}`} inputMode="numeric" value={form.recipient} onChange={(e) => { update('recipient', digitsOnly(e.target.value, 12)); setBeneficiary(null); }} />
            <button type="button" className="btn-outline shrink-0" onClick={lookup} disabled={looking}>{looking ? <Spinner className="h-4 w-4" /> : 'Verify'}</button>
          </div>
        </Field>
        {beneficiary && <div className="flex items-center gap-3 rounded-xl bg-accent-50 p-3 text-sm text-accent-700"><UserCheck className="h-5 w-5" /><span>Recipient: <b>{beneficiary.holderName}</b></span></div>}
        <TextField label="Amount (INR)" inputMode="decimal" placeholder="0.00" value={form.amount} onChange={(e) => update('amount', e.target.value)} error={errors.amount} />
        <TextField label="Description / remarks (optional)" maxLength={255} value={form.description} onChange={(e) => update('description', e.target.value)} />
        <TextField label="Confirm with your password" type="password" value={form.password} onChange={(e) => update('password', e.target.value)} error={errors.password} autoComplete="current-password" />
        <button className="btn-primary w-full">Review transfer</button>
      </form>
      <ConfirmModal open={confirm} title="Confirm transfer" confirmText="Send money" loading={sending} onConfirm={send} onClose={() => setConfirm(false)}
        message={`You are about to send ${formatCurrency(form.amount)} to ${beneficiary?.holderName} (${form.recipient}). This cannot be undone.`} />
    </>
  );
}
