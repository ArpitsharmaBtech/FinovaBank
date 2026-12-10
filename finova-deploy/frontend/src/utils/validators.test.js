import { describe, expect, it } from 'vitest';
import { validateAmount, validatePasswordChange, validateRegistration } from './validators.js';
import { formatCurrency, isCredit, typeLabel } from './format.js';

const valid = {
  fullName: 'Aarav Sharma', email: 'aarav@example.com', dateOfBirth: '1990-01-01',
  address: '12 MG Road', city: 'Pune', state: 'Maharashtra', pinCode: '411001',
  password: 'Strong@123', confirmPassword: 'Strong@123',
};

describe('registration form validation', () => {
  it('accepts a valid form', () => expect(validateRegistration(valid)).toEqual({}));
  it('rejects invalid PIN and email', () => {
    const e = validateRegistration({ ...valid, pinCode: '0123', email: 'nope' });
    expect(e.pinCode).toBeTruthy(); expect(e.email).toBeTruthy();
  });
  it('rejects weak password and mismatch', () => {
    const e = validateRegistration({ ...valid, password: 'weak', confirmPassword: 'other' });
    expect(e.password).toBeTruthy(); expect(e.confirmPassword).toBeTruthy();
  });
  it('rejects under-18 applicants', () => {
    const y = new Date().getFullYear() - 10;
    expect(validateRegistration({ ...valid, dateOfBirth: `${y}-01-01` }).dateOfBirth).toBeTruthy();
  });
});

describe('amount validation', () => {
  it('accepts valid amounts', () => { expect(validateAmount('100')).toBeNull(); expect(validateAmount('10.50')).toBeNull(); });
  it('rejects zero, negative, too many decimals and over-limit', () => {
    expect(validateAmount('0')).toBeTruthy(); expect(validateAmount('-5')).toBeTruthy();
    expect(validateAmount('1.234')).toBeTruthy(); expect(validateAmount('2000000', 1000000)).toBeTruthy();
  });
});

describe('password change validation', () => {
  it('requires strong, matching new password', () => {
    expect(validatePasswordChange({ currentPassword: 'x', newPassword: 'Strong@123', confirmPassword: 'Strong@123' })).toEqual({});
    expect(validatePasswordChange({ currentPassword: '', newPassword: 'weak', confirmPassword: 'x' }).newPassword).toBeTruthy();
  });
});

describe('formatting helpers', () => {
  it('formats INR currency', () => expect(formatCurrency(1500)).toContain('1,500.00'));
  it('classifies credits and labels', () => {
    expect(isCredit('DEPOSIT')).toBe(true); expect(isCredit('TRANSFER_SENT')).toBe(false);
    expect(typeLabel('TRANSFER_RECEIVED')).toBe('Transfer Received');
  });
});
