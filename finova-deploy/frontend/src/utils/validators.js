export const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
export const PIN_RE = /^[1-9]\d{5}$/;
export const ACCOUNT_RE = /^\d{12}$/;
export const PASSWORD_RE = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,64}$/;
export const PASSWORD_HINT = '8-64 characters with upper, lower, digit and special character';

export function validateAmount(value, max) {
  if (value === '' || value == null) return 'Amount is required';
  const n = Number(value);
  if (!Number.isFinite(n) || n <= 0) return 'Enter an amount greater than zero';
  if (!/^\d+(\.\d{1,2})?$/.test(String(value))) return 'Use at most 2 decimal places';
  if (max && n > max) return `Amount cannot exceed ${max.toLocaleString('en-IN')}`;
  return null;
}

export function validateRegistration(v) {
  const e = {};
  if (!v.fullName || v.fullName.trim().length < 3) e.fullName = 'Enter your full name (min 3 characters)';
  if (!EMAIL_RE.test(v.email || '')) e.email = 'Enter a valid email address';
  if (!v.dateOfBirth) e.dateOfBirth = 'Date of birth is required';
  else {
    const dob = new Date(v.dateOfBirth);
    const limit = new Date(); limit.setFullYear(limit.getFullYear() - 18);
    if (dob > limit) e.dateOfBirth = 'You must be at least 18 years old';
  }
  if (!v.address || !v.address.trim()) e.address = 'Address is required';
  if (!v.city || !v.city.trim()) e.city = 'City is required';
  if (!v.state || !v.state.trim()) e.state = 'State is required';
  if (!PIN_RE.test(v.pinCode || '')) e.pinCode = 'Enter a valid 6-digit PIN code';
  if (!PASSWORD_RE.test(v.password || '')) e.password = `Password needs ${PASSWORD_HINT}`;
  if (v.confirmPassword !== v.password) e.confirmPassword = 'Passwords do not match';
  return e;
}

export function validatePasswordChange(v) {
  const e = {};
  if (!v.currentPassword) e.currentPassword = 'Current password is required';
  if (!PASSWORD_RE.test(v.newPassword || '')) e.newPassword = `Password needs ${PASSWORD_HINT}`;
  if (v.newPassword !== v.confirmPassword) e.confirmPassword = 'Passwords do not match';
  return e;
}
