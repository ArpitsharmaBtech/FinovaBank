import { CheckCircle2, Search } from 'lucide-react';
import { useEffect, useState } from 'react';
import { toast } from 'sonner';
import ConfirmModal from '../../components/common/ConfirmModal';
import PageHeader from '../../components/common/PageHeader';
import Spinner from '../../components/common/Spinner';
import StatusBadge from '../../components/common/StatusBadge';
import Field, { TextField } from '../../components/forms/Field';
import { errorMessage } from '../../services/api';
import { managerService } from '../../services/managerService';
import { digitsOnly, formatCurrency } from '../../utils/format';
import { ACCOUNT_RE, validateAmount } from '../../utils/validators';

export default function CashOperation({ mode }) {
  const isDeposit = mode === 'deposit';
  const verb = isDeposit ? 'Deposit' : 'Withdraw';
  const [acc, setAcc] = useState('');
  const [customer, setCustomer] = useState(null);
  const [amount, setAmount] = useState('');
  const [description, setDescription] = useState('');
  const [errors, setErrors] = useState({});
  const [looking, setLooking] = useState(false);
  const [confirm, setConfirm] = useState(false);
  const [busy, setBusy] = useState(false);
  const [receipt, setReceipt] = useState(null);

  useEffect(() => { setAcc(''); setCustomer(null); setAmount(''); setDescription(''); setErrors({}); setReceipt(null); }, [mode]);

  const find = async () => {
    if (!ACCOUNT_RE.test(acc)) return setErrors({ acc: 'Enter a 12-digit account number' });
    setLooking(true); setErrors({}); setCustomer(null);
    try { setCustomer(await managerService.customer(acc)); }
    catch (e) { setErrors({ acc: errorMessage(e) }); } finally { setLooking(false); }
  };

  const review = (e) => {
    e.preventDefault();
    const errs = {};
    if (!customer) errs.acc = 'Find the customer first';
    else if (customer.status !== 'ACTIVE') errs.acc = `Account is ${customer.status}. Only ACTIVE accounts can be used.`;
    const ae = validateAmount(amount, 10000000);
    if (ae) errs.amount = ae;
    else if (!isDeposit && customer && Number(amount) > Number(customer.balance)) errs.amount = 'Amount exceeds the available balance';
    setErrors(errs);
    if (!Object.keys(errs).length) setConfirm(true);
  };

  const submit = async () => {
    setBusy(true);
    try {
      const body = { accountNumber: acc, amount, description: description || undefined };
      const res = isDeposit ? await managerService.deposit(body) : await managerService.withdraw(body);
      setReceipt(res); setConfirm(false);
      toast.success(`${verb} successful`);
    } catch (e) { toast.error(errorMessage(e)); setConfirm(false); } finally { setBusy(false); }
  };

  if (receipt) {
    return (
      <>
        <PageHeader title={`${verb} Money`} />
        <div className="card max-w-lg p-8 text-center">
          <CheckCircle2 className="mx-auto h-14 w-14 text-accent-600" />
          <h2 className="mt-3 text-xl font-bold">{verb} successful</h2>
          <p className="mt-1 text-3xl font-extrabold text-navy-900">{formatCurrency(receipt.amount)}</p>
          <p className="mt-1 text-sm text-slate-500">{isDeposit ? `to ${receipt.receiverName} (${receipt.receiverAccount})` : `from ${receipt.senderName} (${receipt.senderAccount})`}</p>
          <p className="mt-4 text-xs text-slate-400">Transaction reference</p>
          <p className="font-mono text-sm font-semibold">{receipt.reference}</p>
          <button className="btn-primary mt-6" onClick={() => { setReceipt(null); setCustomer(null); setAcc(''); setAmount(''); setDescription(''); }}>New {mode}</button>
        </div>
      </>
    );
  }

  return (
    <>
      <PageHeader title={`${verb} Money`} subtitle={isDeposit ? 'Credit funds to a customer account' : 'Debit funds from a customer account'} />
      <form onSubmit={review} className="card max-w-lg space-y-4 p-6" noValidate>
        <Field label="Customer account number" error={errors.acc}>
          <div className="flex gap-2">
            <input className={`input ${errors.acc ? 'input-error' : ''}`} inputMode="numeric" value={acc} onChange={(e) => { setAcc(digitsOnly(e.target.value, 12)); setCustomer(null); }} />
            <button type="button" className="btn-outline shrink-0" onClick={find} disabled={looking}>{looking ? <Spinner className="h-4 w-4" /> : <><Search className="h-4 w-4" />Find</>}</button>
          </div>
        </Field>
        {customer && (
          <div className="rounded-xl bg-slate-50 p-4 text-sm">
            <div className="flex items-center justify-between"><p className="font-semibold text-navy-900">{customer.fullName}</p><StatusBadge status={customer.status} /></div>
            <p className="mt-1 text-slate-500">{customer.email}</p>
            <p className="mt-2">Current balance: <b>{formatCurrency(customer.balance)}</b></p>
          </div>
        )}
        <TextField label="Amount (INR)" inputMode="decimal" placeholder="0.00" value={amount} onChange={(e) => setAmount(e.target.value)} error={errors.amount} />
        <TextField label="Description (optional)" maxLength={255} value={description} onChange={(e) => setDescription(e.target.value)} />
        <button className={isDeposit ? 'btn-accent w-full' : 'btn-primary w-full'}>Review {mode}</button>
      </form>
      <ConfirmModal open={confirm} title={`Confirm ${mode}`} confirmText={`Confirm ${mode}`} loading={busy} onConfirm={submit} onClose={() => setConfirm(false)}
        message={`${verb} ${formatCurrency(amount)} ${isDeposit ? 'to' : 'from'} ${customer?.fullName} (${acc})?`} />
    </>
  );
}
