import api from './api';

export const authService = {
  register: (body) => api.post('/auth/register', body).then((r) => r.data),
  verifyOtp: (body) => api.post('/auth/verify-otp', body).then((r) => r.data),
  resendOtp: (email) => api.post('/auth/resend-otp', { email }).then((r) => r.data),
  login: (identifier, password) => api.post('/auth/login', { identifier, password }).then((r) => r.data),
  forgotPassword: (accountNumber) => api.post('/auth/forgot-password', { accountNumber }).then((r) => r.data),
  resetPassword: (body) => api.post('/auth/reset-password', body).then((r) => r.data),
  logout: () => api.post('/auth/logout').then((r) => r.data),
};
