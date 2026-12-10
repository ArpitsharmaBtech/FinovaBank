import api from './api';

export const notificationService = {
  list: (page = 0, size = 10) => api.get('/notifications', { params: { page, size } }).then((r) => r.data),
  markRead: (id) => api.put(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.put('/notifications/read-all').then((r) => r.data),
};
