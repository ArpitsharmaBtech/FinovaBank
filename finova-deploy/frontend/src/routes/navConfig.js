import { ArrowDownToLine, ArrowLeftRight, ArrowUpFromLine, BarChart3, Bell, FileText, KeyRound, LayoutDashboard, Receipt, User, Users, Wallet } from 'lucide-react';

export const customerNav = [
  { to: '/customer', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/customer/account', label: 'My Account', icon: Wallet },
  { to: '/customer/transfer', label: 'Money Transfer', icon: ArrowLeftRight },
  { to: '/customer/transactions', label: 'Transaction History', icon: Receipt },
  { to: '/customer/notifications', label: 'Notifications', icon: Bell },
  { to: '/customer/profile', label: 'Profile', icon: User },
  { to: '/customer/change-password', label: 'Change Password', icon: KeyRound },
  { to: '/customer/statement', label: 'Account Statement', icon: FileText },
];

export const managerNav = [
  { to: '/manager', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/manager/customers', label: 'Customers', icon: Users },
  { to: '/manager/deposit', label: 'Deposit Money', icon: ArrowDownToLine },
  { to: '/manager/withdraw', label: 'Withdraw Money', icon: ArrowUpFromLine },
  { to: '/manager/transactions', label: 'Transactions', icon: Receipt },
  { to: '/manager/analytics', label: 'Analytics', icon: BarChart3 },
  { to: '/manager/notifications', label: 'Notifications', icon: Bell },
];
