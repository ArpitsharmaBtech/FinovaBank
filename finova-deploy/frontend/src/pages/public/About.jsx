export default function About() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-16 sm:px-6">
      <h1 className="text-4xl font-bold">About Finova</h1>
      <p className="mt-5 text-lg leading-relaxed text-slate-600">Finova is a digital banking platform that connects customers and bank managers through one secure, transparent system. Customers can register, verify their email address, receive a unique account number and bank online. Managers keep centralised control over approvals, deposits, withdrawals and account status.</p>
      <div className="mt-10 grid gap-6 sm:grid-cols-3">
        {[['Accuracy', 'All money is handled with exact decimal arithmetic and atomic database transactions.'], ['Accountability', 'Completed transactions are immutable and sensitive actions are audit-logged.'], ['Privacy', 'Customers can only access their own information. Secrets are never exposed.']].map(([t, d]) => (
          <div key={t} className="card p-6"><h3 className="font-semibold">{t}</h3><p className="mt-2 text-sm text-slate-500">{d}</p></div>
        ))}
      </div>
    </div>
  );
}
