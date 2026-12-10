import axios from 'axios';
import { clearAuth, getAuth } from '../utils/storage';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
  timeout: 20000,
});

api.interceptors.request.use((config) => {
  const auth = getAuth();
  if (auth?.token) config.headers.Authorization = `Bearer ${auth.token}`;
  return config;
});

api.interceptors.response.use(
  (res) => res,
  (err) => {
    const url = err.config?.url || '';
    if (err.response?.status === 401 && !url.includes('/auth/login') && getAuth()) {
      clearAuth();
      window.location.assign('/login?expired=1');
    }
    return Promise.reject(err);
  },
);

export const errorMessage = (e) =>
  e?.response?.data?.message || (e?.code === 'ERR_NETWORK' ? 'Cannot reach the server. Is the backend running?' : e?.message) || 'Something went wrong';

export const fieldErrors = (e) => e?.response?.data?.details || {};

export default api;
