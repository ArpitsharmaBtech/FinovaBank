import { Clock, Mail, MapPin, Phone } from 'lucide-react';

const items = [
  [Mail, 'Email', 'support@finova.example'], [Phone, 'Phone', '+91 20 0000 0000'],
  [MapPin, 'Head office', 'Pune, Maharashtra, India'], [Clock, 'Support hours', 'Mon-Sat, 9:00 AM - 6:00 PM IST'],
];

export default function Contact() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-16 sm:px-6">
      <h1 className="text-4xl font-bold">Contact us</h1>
      <p className="mt-4 text-slate-600">Questions about your account or application? Reach out through any of the channels below. (Replace these placeholder details with your bank's real contact information.)</p>
      <div className="mt-10 grid gap-5 sm:grid-cols-2">
        {items.map(([Icon, t, v]) => (
          <div key={t} className="card flex items-center gap-4 p-5"><span className="rounded-xl bg-royal-50 p-3 text-royal-600"><Icon className="h-5 w-5" /></span><div><p className="text-sm text-slate-500">{t}</p><p className="font-semibold text-navy-900">{v}</p></div></div>
        ))}
      </div>
    </div>
  );
}
