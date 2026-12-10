import { Download } from 'lucide-react';
import { useState } from 'react';
import { toast } from 'sonner';
import PageHeader from '../../components/common/PageHeader';
import Spinner from '../../components/common/Spinner';
import Field from '../../components/forms/Field';
import { customerService } from '../../services/customerService';
import { downloadBlob, filenameFromHeaders } from '../../utils/download';

export default function Statement() {
  const [form, setForm] = useState({ from: '', to: '', format: 'pdf' });
  const [loading, setLoading] = useState(false);

  const download = async () => {
    if (form.from && form.to && form.from > form.to) return toast.error("'From' date must not be after 'To' date");
    setLoading(true);
    try {
      const res = await customerService.statement(form);
      downloadBlob(res.data, filenameFromHeaders(res.headers, `finova-statement.${form.format}`));
      toast.success('Statement downloaded');
    } catch (err) {
      let msg = 'Could not download the statement';
      try { msg = JSON.parse(await err.response.data.text()).message || msg; } catch { /* keep default */ }
      toast.error(msg);
    } finally { setLoading(false); }
  };

  return (
    <>
      <PageHeader title="Account Statement" subtitle="Download your transactions as PDF or CSV. Leave dates empty for the full history." />
      <div className="card grid max-w-xl gap-4 p-6 sm:grid-cols-2">
        <Field label="From date"><input type="date" className="input" value={form.from} onChange={(e) => setForm({ ...form, from: e.target.value })} /></Field>
        <Field label="To date"><input type="date" className="input" value={form.to} onChange={(e) => setForm({ ...form, to: e.target.value })} /></Field>
        <Field label="Format" className="sm:col-span-2">
          <select className="input" value={form.format} onChange={(e) => setForm({ ...form, format: e.target.value })}><option value="pdf">PDF</option><option value="csv">CSV</option></select>
        </Field>
        <button className="btn-primary sm:col-span-2" onClick={download} disabled={loading}>{loading ? <Spinner className="h-4 w-4" /> : <Download className="h-4 w-4" />}Download statement</button>
      </div>
    </>
  );
}
