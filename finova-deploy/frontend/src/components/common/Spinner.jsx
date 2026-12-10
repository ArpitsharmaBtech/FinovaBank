import { Loader2 } from 'lucide-react';

export default function Spinner({ className = '' }) {
  return <Loader2 className={`h-5 w-5 animate-spin ${className}`} aria-label="Loading" />;
}

export function PageLoader() {
  return <div className="flex items-center justify-center py-24 text-royal-600"><Spinner className="h-8 w-8" /></div>;
}

export function ErrorBox({ message, onRetry }) {
  return (
    <div className="card border-red-200 bg-red-50 p-5 text-sm text-red-700">
      <p>{message}</p>
      {onRetry && <button className="btn-outline btn-sm mt-3" onClick={onRetry}>Try again</button>}
    </div>
  );
}
