import api from './api';

const clean = (p) => Object.fromEntries(Object.entries(p).filter(([, v]) => v !== '' && v != null));

export const customerService = {
  dashboard: () => api.get('/customer/dashboard').then((r) => r.data),
  account: () => api.get('/customer/account').then((r) => r.data),
  profile: () => api.get('/customer/profile').then((r) => r.data),
  updateProfile: (body) => api.put('/customer/profile', body).then((r) => r.data),
  requestEmailChange: (newEmail) => api.post('/customer/profile/email-change', { newEmail }).then((r) => r.data),
  verifyEmailChange: (newEmail, otp) => api.post('/customer/profile/email-change/verify', { newEmail, otp }).then((r) => r.data),
  changePassword: (body) => api.put('/customer/change-password', body).then((r) => r.data),
  transactions: (params) => api.get('/customer/transactions', { params: clean(params) }).then((r) => r.data),
  transaction: (id) => api.get(`/customer/transactions/${id}`).then((r) => r.data),
  statement: (params) => api.get('/customer/statement', { params: clean(params), responseType: 'blob' }),
  beneficiary: (accountNumber) => api.get(`/transfers/beneficiary/${accountNumber}`).then((r) => r.data),
  transfer: (body, idempotencyKey) =>
    api.post('/transfers', body, { headers: { 'Idempotency-Key': idempotencyKey } }).then((r) => r.data),
};
