import { Link, Navigate, Route, Routes } from 'react-router-dom';
import DashboardLayout from '../layouts/DashboardLayout';
import PublicLayout from '../layouts/PublicLayout';
import ForgotPassword from '../pages/auth/ForgotPassword';
import Login from '../pages/auth/Login';
import Register from '../pages/auth/Register';
import ResetPassword from '../pages/auth/ResetPassword';
import VerifyOtp from '../pages/auth/VerifyOtp';
import ChangePassword from '../pages/customer/ChangePassword';
import MyAccount from '../pages/customer/MyAccount';
import Overview from '../pages/customer/Overview';
import Profile from '../pages/customer/Profile';
import Statement from '../pages/customer/Statement';
import Transfer from '../pages/customer/Transfer';
import Analytics from '../pages/manager/Analytics';
import CashOperation from '../pages/manager/CashOperation';
import Customers from '../pages/manager/Customers';
import ManagerDashboard from '../pages/manager/ManagerDashboard';
import About from '../pages/public/About';
import Contact from '../pages/public/Contact';
import Features from '../pages/public/Features';
import Landing from '../pages/public/Landing';
import NotificationsView from '../components/dashboard/NotificationsView';
import TransactionsView from '../components/dashboard/TransactionsView';
import ProtectedRoute from './ProtectedRoute';
import { customerNav, managerNav } from './navConfig';

const NotFound = () => (
  <div className="flex min-h-screen flex-col items-center justify-center text-center">
    <p className="text-5xl font-extrabold text-navy-900">404</p>
    <p className="mt-2 text-slate-600">This page could not be found.</p>
    <Link to="/" className="btn-primary mt-6">Back to home</Link>
  </div>
);

export default function AppRoutes() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route path="/" element={<Landing />} />
        <Route path="/about" element={<About />} />
        <Route path="/features" element={<Features />} />
        <Route path="/contact" element={<Contact />} />
      </Route>

      <Route path="/register" element={<Register />} />
      <Route path="/verify-otp" element={<VerifyOtp />} />
      <Route path="/login" element={<Login />} />
      <Route path="/forgot-password" element={<ForgotPassword />} />
      <Route path="/reset-password" element={<ResetPassword />} />

      <Route element={<ProtectedRoute role="CUSTOMER" />}>
        <Route path="/customer" element={<DashboardLayout nav={customerNav} basePath="/customer" roleLabel="Customer" />}>
          <Route index element={<Overview />} />
          <Route path="account" element={<MyAccount />} />
          <Route path="transfer" element={<Transfer />} />
          <Route path="transactions" element={<TransactionsView scope="customer" />} />
          <Route path="notifications" element={<NotificationsView />} />
          <Route path="profile" element={<Profile />} />
          <Route path="change-password" element={<ChangePassword />} />
          <Route path="statement" element={<Statement />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute role="BANK_MANAGER" />}>
        <Route path="/manager" element={<DashboardLayout nav={managerNav} basePath="/manager" roleLabel="Bank Manager" />}>
          <Route index element={<ManagerDashboard />} />
          <Route path="customers" element={<Customers />} />
          <Route path="deposit" element={<CashOperation mode="deposit" />} />
          <Route path="withdraw" element={<CashOperation mode="withdraw" />} />
          <Route path="transactions" element={<TransactionsView scope="manager" />} />
          <Route path="analytics" element={<Analytics />} />
          <Route path="notifications" element={<NotificationsView />} />
        </Route>
      </Route>

      <Route path="/home" element={<Navigate to="/" replace />} />
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
