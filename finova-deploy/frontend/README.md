# Finova - Frontend

React 18 + Vite + Tailwind CSS + React Router + Axios + Recharts + Sonner + Lucide icons.
Every screen reads and writes real data through the Finova backend REST API (no mock data).
See `HOW_TO_RUN_FRONTEND.txt` for quick start.

## Structure
```
src/
  components/ common, layout, forms, dashboard (shared TransactionsView, NotificationsView)
  pages/      public, auth, customer, manager
  layouts/    PublicLayout, AuthLayout, DashboardLayout
  routes/     AppRoutes, ProtectedRoute (role guard), navConfig
  services/   api.js (Axios + JWT interceptor), auth/customer/manager/notification services
  context/    AuthContext     hooks/ useFetch, useDebounce     utils/ validators, format, download
```
The JWT is kept in localStorage only for the session; all data lives in MySQL via the backend. A 401 response clears the session and returns to login.
