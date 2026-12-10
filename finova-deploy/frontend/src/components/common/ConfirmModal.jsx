import Modal from './Modal';
import Spinner from './Spinner';

export default function ConfirmModal({ open, title, message, confirmText = 'Confirm', danger = false, loading = false, onConfirm, onClose, children }) {
  return (
    <Modal open={open} onClose={loading ? undefined : onClose} title={title}>
      {message && <p className="text-sm text-slate-600">{message}</p>}
      {children}
      <div className="mt-6 flex justify-end gap-3">
        <button className="btn-outline" onClick={onClose} disabled={loading}>Cancel</button>
        <button className={danger ? 'btn-danger' : 'btn-primary'} onClick={onConfirm} disabled={loading}>
          {loading && <Spinner className="h-4 w-4" />}{confirmText}
        </button>
      </div>
    </Modal>
  );
}
