export default function Field({ label, error, hint, children, className = '' }) {
  return (
    <div className={className}>
      {label && <label className="label">{label}</label>}
      {children}
      {error ? <p className="mt-1 text-xs text-red-600">{error}</p> : hint ? <p className="mt-1 text-xs text-slate-400">{hint}</p> : null}
    </div>
  );
}

export function TextField({ label, error, hint, className = '', ...props }) {
  return (
    <Field label={label} error={error} hint={hint} className={className}>
      <input className={`input ${error ? 'input-error' : ''}`} {...props} />
    </Field>
  );
}
