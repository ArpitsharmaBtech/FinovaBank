import { Link } from 'react-router-dom';

const groups = [
  ['For customers', ['OTP-verified registration and unique 12-digit account number', 'Login with account number and password', 'Balance, deposits, withdrawals and transfer totals', 'Transfer money to other active Finova accounts', 'Searchable transaction history with date and type filters', 'PDF and CSV account statements', 'In-app notifications and email alerts', 'Profile management with OTP-verified email changes']],
  ['For bank managers', ['Approve, reject, block and unblock accounts', 'Search and filter every customer with sorting and pagination', 'Deposit and withdraw money with full validation', 'Monitor every transaction across the bank', 'Live statistics and analytics from the database', 'Notifications for new applications']],
  ['Platform safeguards', ['JWT authentication and role-based authorisation', 'BCrypt password hashing and hashed OTPs', 'Pessimistic locking and idempotency keys to stop double spending', 'Immutable transaction records and audit logs']],
];

export default function Features() {
  return (
    <div className="mx-auto max-w-5xl px-4 py-16 sm:px-6">
      <h1 className="text-4xl font-bold">Features</h1>
      <div className="mt-10 grid gap-6 md:grid-cols-2">
        {groups.map(([title, items]) => (
          <div key={title} className="card p-6">
            <h2 className="text-lg font-semibold">{title}</h2>
            <ul className="mt-4 space-y-2.5 text-sm text-slate-600">{items.map((i) => <li key={i} className="flex gap-2"><span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-accent-500" />{i}</li>)}</ul>
          </div>
        ))}
      </div>
      <Link to="/register" className="btn-primary mt-10">Get Started</Link>
    </div>
  );
}
