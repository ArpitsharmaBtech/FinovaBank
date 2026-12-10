import { ChevronLeft, ChevronRight } from 'lucide-react';

export default function Pagination({ page, totalPages, totalElements, onChange }) {
  if (!totalElements) return null;
  return (
    <div className="flex flex-col items-center justify-between gap-3 border-t border-slate-100 px-4 py-3 text-sm text-slate-500 sm:flex-row">
      <span>{totalElements} record{totalElements === 1 ? '' : 's'} · Page {page + 1} of {Math.max(totalPages, 1)}</span>
      <div className="flex gap-2">
        <button className="btn-outline btn-sm" disabled={page <= 0} onClick={() => onChange(page - 1)}><ChevronLeft className="h-4 w-4" />Prev</button>
        <button className="btn-outline btn-sm" disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)}>Next<ChevronRight className="h-4 w-4" /></button>
      </div>
    </div>
  );
}
