import { useState, type FormEvent } from 'react';
import { Lock, Mail, ShieldCheck, User as UserIcon } from 'lucide-react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { TechStoreLogo } from '../../components/common/TechStoreLogo';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';

export function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const { login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = (location.state as { from?: string } | null)?.from || '/';

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const user = await login({ email, password });
      showToast(`Welcome back, ${user.fullName}!`);
      if (user.role === 'ADMIN' && redirectTo === '/') {
        navigate('/admin', { replace: true });
      } else {
        navigate(redirectTo, { replace: true });
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to sign in');
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (role: 'CUSTOMER' | 'ADMIN') => {
    setEmail(role === 'ADMIN' ? 'admin@techstore.lk' : 'customer@techstore.lk');
    setPassword('demo1234');
    setError('');
  };

  return (
    <div className="min-h-[75vh] bg-slate-50 flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-md bg-white rounded-3xl border border-slate-200 shadow-xl shadow-slate-900/5 p-7 sm:p-9">
        <div className="text-center mb-7">
          <div className="flex justify-center mb-4">
            <TechStoreLogo />
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900">Sign in to TechStore</h1>
          <p className="text-sm text-slate-500 mt-1">
            Access your orders, saved wishlist, and express checkout
          </p>
        </div>

        {/* Quick Demo Credentials */}
        <div className="mb-6 p-3.5 rounded-2xl bg-blue-50 border border-blue-100">
          <p className="text-xs font-bold text-blue-800 mb-2">Quick Demo Login:</p>
          <div className="grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => fillDemo('CUSTOMER')}
              className="inline-flex items-center justify-center gap-1.5 py-2 px-3 rounded-xl bg-white border border-blue-200 text-xs font-semibold text-blue-700 hover:bg-blue-100/60 transition-colors"
            >
              <UserIcon className="w-3.5 h-3.5" />
              Customer Demo
            </button>
            <button
              type="button"
              onClick={() => fillDemo('ADMIN')}
              className="inline-flex items-center justify-center gap-1.5 py-2 px-3 rounded-xl bg-white border border-blue-200 text-xs font-semibold text-blue-700 hover:bg-blue-100/60 transition-colors"
            >
              <ShieldCheck className="w-3.5 h-3.5" />
              Admin Demo
            </button>
          </div>
        </div>

        {error && (
          <div className="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-xs font-medium text-rose-700">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-slate-600 mb-1.5">
              Email Address
            </label>
            <div className="relative">
              <Mail className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                className="w-full pl-10 pr-4 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-600/15"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-slate-600 mb-1.5">
              Password
            </label>
            <div className="relative">
              <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="password"
                required
                minLength={4}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="w-full pl-10 pr-4 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600 focus:ring-2 focus:ring-blue-600/15"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full py-3 px-4 rounded-xl bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white font-bold text-sm shadow-sm shadow-blue-600/20 transition-colors"
          >
            {submitting ? 'Signing In...' : 'Sign In'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-600">
          New to TechStore?{' '}
          <Link to="/register" className="font-bold text-blue-600 hover:text-blue-700">
            Create an account
          </Link>
        </p>
      </div>
    </div>
  );
}
