import { useState } from 'react';
import { Outlet } from 'react-router-dom';
import Sidebar from '../components/layout/Sidebar';
import Topbar from '../components/layout/Topbar';

export default function DashboardLayout({ nav, basePath, roleLabel }) {
  const [open, setOpen] = useState(false);
  return (
    <div className="min-h-screen lg:pl-64">
      <Sidebar nav={nav} open={open} onClose={() => setOpen(false)} roleLabel={roleLabel} />
      <Topbar onMenu={() => setOpen(true)} basePath={basePath} />
      <main className="mx-auto max-w-7xl p-4 sm:p-6 lg:p-8"><Outlet /></main>
    </div>
  );
}
