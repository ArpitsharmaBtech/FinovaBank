import { Link } from 'react-router-dom';
import Logo from '../common/Logo';

export default function Footer() {
  return (
    <footer className="bg-navy-950 text-white/70">
      <div className="mx-auto grid max-w-7xl gap-10 px-4 py-14 sm:px-6 md:grid-cols-4 lg:px-8">
        <div className="md:col-span-2">
          <Logo light />
          <p className="mt-4 max-w-sm text-sm leading-relaxed">Smart Digital Banking &amp; Financial Management System. Secure accounts, instant transfers and complete transparency.</p>
        </div>
        <div>
          <p className="mb-3 text-sm font-semibold text-white">Useful links</p>
          <ul className="space-y-2 text-sm">
            <li><Link className="hover:text-white" to="/about">About Finova</Link></li>
            <li><Link className="hover:text-white" to="/features">Features</Link></li>
            <li><Link className="hover:text-white" to="/register">Open an account</Link></li>
            <li><Link className="hover:text-white" to="/forgot-password">Forgot password</Link></li>
          </ul>
        </div>
        <div>
          <p className="mb-3 text-sm font-semibold text-white">Contact</p>
          <ul className="space-y-2 text-sm">
            <li>support@finova.example</li>
            <li>+91 20 0000 0000</li>
            <li>Pune, Maharashtra, India</li>
          </ul>
        </div>
      </div>
      <div className="border-t border-white/10 py-5 text-center text-xs text-white/40">© {new Date().getFullYear()} Finova. All rights reserved.</div>
    </footer>
  );
}
