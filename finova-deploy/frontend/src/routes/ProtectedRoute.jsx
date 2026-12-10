import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function ProtectedRoute({ role }) {
  const { user } = useAuth();
  const location = useLocation();
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (user.role !== role) {
    return (
      <div className="flex min-h-screen flex-col items-center justify-center px-4 text-center">
        <p className="text-5xl font-extrabold text-navy-900">403</p>
        <p className="mt-2 text-slate-600">You do not have permission to view this page.</p>
        <Navigate to={user.role === 'BANK_MANAGER' ? '/manager' : '/customer'} replace />
      </div>
    );
  }
  return <Outlet />;
}
