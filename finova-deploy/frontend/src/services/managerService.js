import api from './api';

const clean = (p) => Object.fromEntries(Object.entries(p).filter(([, v]) => v !== '' && v != null));

export const managerService = {
  dashboard: () => api.get('/manager/dashboard').then((r) => r.data),
  analytics: () => api.get('/manager/analytics').then((r) => r.data),
  customers: (params) => api.get('/manager/customers', { params: clean(params) }).then((r) => r.data),
  customer: (accountNumber) => api.get(`/manager/customers/${accountNumber}`).then((r) => r.data),
  approve: (id) => api.put(`/manager/customers/${id}/approve`).then((r) => r.data),
  reject: (id, reason) => api.put(`/manager/customers/${id}/reject`, { reason }).then((r) => r.data),
  block: (id) => api.put(`/manager/customers/${id}/block`).then((r) => r.data),
  unblock: (id) => api.put(`/manager/customers/${id}/unblock`).then((r) => r.data),
  deposit: (body) => api.post('/manager/deposits', body).then((r) => r.data),
  withdraw: (body) => api.post('/manager/withdrawals', body).then((r) => r.data),
  transactions: (params) => api.get('/manager/transactions', { params: clean(params) }).then((r) => r.data),
  transaction: (id) => api.get(`/manager/transactions/${id}`).then((r) => r.data),
};
